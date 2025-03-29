package bot.com.service;

import bot.com.model.TelegramUpdate;
import bot.com.repository.AdminRepository;
import bot.com.session.EditSessionManager;
import bot.com.session.PostSessionManager;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class TelegramBotService {

    private final MessageService messageService;
    private final AdminService adminService;
    private final PostSessionManager postSessionManager;
    private final AdminRepository adminRepository;
    private final EditSessionManager editSessionManager;

    public TelegramBotService(MessageService messageService, AdminService adminService, PostSessionManager postSessionManager, AdminRepository adminRepository, EditSessionManager editSessionManager) {
        this.messageService = messageService;
        this.adminService = adminService;
        this.postSessionManager = postSessionManager;
        this.adminRepository = adminRepository;
        this.editSessionManager = editSessionManager;
    }

    private void handleCallback(TelegramUpdate.CallbackQuery query) {
        String data = query.getData();
        long chatId = query.getFrom().getId();

        if (data.startsWith("DELETE_POST:")) {
            long postId = Long.parseLong(data.split(":")[1]);
            adminService.deletePost(postId, chatId);
        }

        if (data.startsWith("PUBLISH_NOW:")) {
            long postId = Long.parseLong(data.split(":")[1]);
            adminService.publishNow(postId, chatId);
        }

        if (data.startsWith("EDIT_POST:")) {
            long postId = Long.parseLong(data.split(":")[1]);
            adminService.startEditingPost(postId, chatId);
        }

        if (data.startsWith("DELETE_FILE:")) {
            long mediaId = Long.parseLong(data.split(":")[1]);
            System.out.println(mediaId + " колбэк дата");
            adminService.deleteMedia(chatId, mediaId);
        }
        if (data.startsWith("EDIT_FILE:")) {
            long mediaId = Long.parseLong(data.split(":")[1]);
            System.out.println(mediaId + "колбэк дата");
            adminService.editMedia(chatId, mediaId);
        }
    }

    // ✅ Обработка команд
    public void processUpdate(TelegramUpdate update) {
        if (update.getCallbackQuery() != null) {
            System.out.println("метод обработки callback query");
            handleCallback(update.getCallbackQuery());
            return;
        }
        if (update.getMessage() != null) {
            System.out.println("бот зашел в метод обработки update");
            if (!adminRepository.existsByTelegramId(update.getMessage().getChat().getId())) {
                messageService.sendMessage(update.getMessage().getChat().getId(), "Вы не являетесь админом (chatId: " + update.getMessage().getChat().getId() + ")");
                return;
            }

            if (update.getMessage().getText() == null && update.getMessage().getCaption() != null) update.getMessage().setText(update.getMessage().getCaption());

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
                    }else if (update.getMessage().getText().startsWith("✏ Изменить текст")) {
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
                        messageService.sendKeyboard(update.getMessage().getChat().getId(), "Продолжаем редактирование", keyboard);
                        return;
                    }
                }
            }

            if (messageService.getWaitingUsers().containsKey(update.getMessage().getChat().getId())) {
                System.out.println("бот ждет сообщение");
                messageService.receiveMessage(update); // Если бот ждет сообщение, передаем его в receiveMessage()
                return;
            }
            if (update.getMessage().getText() != null) {
                String command = update.getMessage().getText().trim();
                long chatId = update.getMessage().getChat().getId();

                if (command.startsWith("➕ Добавить пост")) {
                    adminService.startPostCreation(chatId);
                } else if (command.startsWith("/start")) {
                    messageService.sendStartKeyboard(chatId);
                } else if (command.startsWith("📋 Список постов")) {
                    adminService.listAllPosts(chatId);
                } else {
                    messageService.sendMessage(chatId, "❌ Неизвестная команда.");
                }
            }
        }
    }
}
