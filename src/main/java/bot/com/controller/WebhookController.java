package bot.com.controller;

import bot.com.repository.AdminRepository;
import bot.com.service.AdminService;
import bot.com.service.MessageIdStorageService;
import bot.com.session.EditSessionManager;
import bot.com.session.PostSessionManager;
import bot.com.session.PostViewSessionManager;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import bot.com.model.TelegramUpdate;

import java.util.*;

@RestController
@RequestMapping("/webhook")
public class WebhookController {

    private final MessageController messageController;
    private final AdminService adminService;
    private final PostSessionManager postSessionManager;
    private final AdminRepository adminRepository;
    private final EditSessionManager editSessionManager;
    private final MessageIdStorageService messageIdStorageService;
    private final PostViewSessionManager postViewSessionManager;

    public WebhookController(MessageController messageController, AdminService adminService, PostSessionManager postSessionManager, AdminRepository adminRepository, EditSessionManager editSessionManager, MessageIdStorageService messageIdStorageService, PostViewSessionManager postViewSessionManager) {
        this.messageController = messageController;
        this.adminService = adminService;
        this.postSessionManager = postSessionManager;
        this.adminRepository = adminRepository;
        this.editSessionManager = editSessionManager;
        this.messageIdStorageService = messageIdStorageService;
        this.postViewSessionManager = postViewSessionManager;
    }

    @PostMapping
    public ResponseEntity<String> receiveUpdate(@RequestBody TelegramUpdate update) {
        System.out.println("🔹 Webhook получен: " + update);
        processUpdate(update);
        return ResponseEntity.ok("OK");
    }

    private void handleCallback(TelegramUpdate.CallbackQuery query) {
        String data = query.getData();
        long chatId = query.getFrom().getId();

        if (data.startsWith("SHOW_POST")) {
            if (messageIdStorageService.hasMessageId(chatId)) {
                messageController.deleteMessage(chatId, messageIdStorageService.getMessageId(chatId));
                messageIdStorageService.removeMessageId(chatId);
            }
            int postId = Integer.parseInt(data.substring(9));
            postViewSessionManager.getOrCreateSession(chatId).setCurrentIndex(postId);
            adminService.showPosts(chatId, postId);
        }

        if (data.startsWith("MAIN_MENU")) {
            if (postViewSessionManager.hasSession(chatId)) {
                postViewSessionManager.clearSession(chatId, messageController);
            }
            sendMainMenu(chatId);
        }

        if (data.startsWith("POSTS")) {
            List<List<Map<String, Object>>> keyboard = List.of(
                    List.of(
                            messageController.button("\uD83D\uDC40 Просмотр постов", "SHOW_POST" + 0)
                    ),
                    List.of(
                            messageController.button("\uD83D\uDD19 Назад", "MAIN_MENU")
                    )
            );
            messageController.editMessageTextAndKeyboard(chatId, messageIdStorageService.getMessageId(chatId), "Управление постами:", keyboard);
            return;
        }

        if (data.startsWith("DELETE_POST:")) {
            long postId = Long.parseLong(data.split(":")[1]);
            adminService.deletePost(postId, chatId);
            return;
        }

        if (data.startsWith("PUBLISH_NOW:")) {
            long postId = Long.parseLong(data.split(":")[1]);
            adminService.publishNow(postId, chatId);
            return;
        }

        if (data.startsWith("EDIT_POST:")) {
            long postId = Long.parseLong(data.split(":")[1]);
            adminService.startEditingPost(postId, chatId);
            return;
        }

        if (data.startsWith("DELETE_FILE:")) {
            long mediaId = Long.parseLong(data.split(":")[1]);
            System.out.println(mediaId + " колбэк дата");
            adminService.deleteMedia(chatId, mediaId);
            return;
        }

        if (data.startsWith("EDIT_FILE:")) {
            long mediaId = Long.parseLong(data.split(":")[1]);
            System.out.println(mediaId + "колбэк дата");
            adminService.editMedia(chatId, mediaId);
        }
    }

    public void processUpdate(TelegramUpdate update) {
        if (update.getCallbackQuery() != null) {
            System.out.println("метод обработки callback query");
            handleCallback(update.getCallbackQuery());
            return;
        }
        if (update.getMessage() != null) {
            System.out.println("бот зашел в метод обработки update");
            if (!adminRepository.existsByChatId(update.getMessage().getChat().getId())) {
                messageController.sendMessage(update.getMessage().getChat().getId(), "Вы не являетесь админом (chatId: " + update.getMessage().getChat().getId() + ")");
                return;
            }

            if (update.getMessage().getText() == null && update.getMessage().getCaption() != null)
                update.getMessage().setText(update.getMessage().getCaption());

            if (postSessionManager.hasSession(update.getMessage().getChat().getId())) {
                if (postSessionManager.getSession(update.getMessage().getChat().getId()).isWaitingForMedia()) {
                    if (update.getMessage().getText() != null) {
                        if (update.getMessage().getText().startsWith("/done")) {
                            adminService.handleDoneCommandWithCreation(update.getMessage().getChat().getId());
                            return;
                        }
                    }
                    System.out.println("бот зашел в метод обработки медиа");
                    adminService.handleMediaMessage(update);
                    return;
                }
            }

            if (editSessionManager.hasSession(update.getMessage().getChat().getId())) {
                if (update.getMessage().getText() != null) {
                    if (update.getMessage().getText().startsWith("\uD83D\uDCE4 Добавить медиа")) {
                        adminService.addMediaToPost(update.getMessage().getChat().getId());
                        return;
                    } else if (update.getMessage().getText().startsWith("✏ Изменить текст")) {
                        adminService.editPostText(update.getMessage().getChat().getId());
                        return;
                    } else if (update.getMessage().getText().startsWith("🖼 Изменить медиа")) {
                        adminService.showPostMedia(update.getMessage().getChat().getId());
                        return;
                    } else if (update.getMessage().getText().startsWith("✅ Готово")) {
                        adminService.finishEditing(update.getMessage().getChat().getId());
                        return;
                    } else if (update.getMessage().getText().startsWith("✅ Сохранить")) {
                        adminService.savePostAfterEditing(update.getMessage().getChat().getId());
                        return;
                    } else if (update.getMessage().getText().startsWith("\uD83D\uDCBE Продолжить редактирование")) {
                        List<String> keyboard = List.of("✏ Изменить текст", "🖼 Изменить медиа", "✅ Готово");
                        messageController.sendKeyboard(update.getMessage().getChat().getId(), "Продолжаем редактирование", keyboard);
                        return;
                    }
                }
            }

            if (messageController.getWaitingUsers().containsKey(update.getMessage().getChat().getId())) {
                System.out.println("бот ждет сообщение");
                messageController.receiveMessage(update); // Если бот ждет сообщение, передаем его в receiveMessage()
                return;
            }

            if (update.getMessage().getText() != null) {
                String command = update.getMessage().getText().trim();
                long chatId = update.getMessage().getChat().getId();

                if (command.startsWith("/start")) {
                    sendMainMenu(chatId);
                }
            }
        }
    }

    private void sendMainMenu(long chatId) {
        List<List<Map<String, Object>>> keyboard = List.of(
                List.of(messageController.button("\uD83D\uDD10 Админ-панель", "ADMIN_COMMANDS")),
                List.of(messageController.button("\uD83D\uDCEC Посты", "POSTS"))
        );

        if (messageIdStorageService.hasMessageId(chatId)) {
            long messageId = messageIdStorageService.getMessageId(chatId);
            messageController.editMessageTextAndKeyboard(chatId, messageId, "Выберите, с чем хотите работать:", keyboard);
        } else {
            long newMessageId = messageController.sendMessageWithKeyboard(chatId, "Выберите, с чем хотите работать:", keyboard);
            messageIdStorageService.saveMessageId(chatId, newMessageId);
        }

    }
}