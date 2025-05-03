package bot.com.controller;

import bot.com.repository.AdminRepository;
import bot.com.service.CreatePostService;
import bot.com.service.MessageIdStorageService;
import bot.com.service.PostEditService;
import bot.com.service.PostService;
import bot.com.session.GlobalSessionManager;
import bot.com.session.PostCreationSession;
import bot.com.session.PostViewSessionManager;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import bot.com.model.TelegramUpdate;

import java.util.*;

@RestController
@RequestMapping("/webhook")
public class WebhookController {

    private final MessageController messageController;
    private final PostService postService;

    private final CreatePostService createPostService;

    private final PostEditService postEditService;
    private final GlobalSessionManager globalSessionManager;

    private final AdminRepository adminRepository;
    private final MessageIdStorageService messageIdStorageService;
    private final PostViewSessionManager postViewSessionManager;

    public WebhookController(MessageController messageController, PostService adminService, CreatePostService createPostService, PostEditService postEditService, GlobalSessionManager globalSessionManager, AdminRepository adminRepository, MessageIdStorageService messageIdStorageService, PostViewSessionManager postViewSessionManager) {
        this.messageController = messageController;
        this.postService = adminService;
        this.createPostService = createPostService;
        this.postEditService = postEditService;
        this.globalSessionManager = globalSessionManager;
        this.adminRepository = adminRepository;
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

        if (data.startsWith("ADD_MEDIA")) {
            postEditService.addMediaToPost(chatId);
            return;
        }

        if (data.startsWith("SHOW_POST:")) {
            if (globalSessionManager.hasSession(chatId)) {
                globalSessionManager.clearSession(chatId);
            }
            int postId = Integer.parseInt(data.split(":")[1]);
            postViewSessionManager.getOrCreateSession(chatId).setCurrentIndex(postId);
            postService.showPosts(chatId, postId);
            return;
        }

        if (data.startsWith("ADD_POST")) {
            createPostService.start(chatId);
            return;
        }

        if (data.startsWith("MAIN_MENU")) {
            if (postViewSessionManager.hasSession(chatId)) {
                postViewSessionManager.clearSession(chatId, messageController);
            }
            sendMainMenu(chatId);
            return;
        }

        if (data.startsWith("PARSE_POST")) {
            createPostService.parse(chatId);
            return;
        }

        if (data.startsWith("DONE_CREATION")) {
            createPostService.endCreation(chatId);
            return;
        }

        if (data.startsWith("CANCEL_CREATION")) {
            globalSessionManager.clearSession(chatId);
            messageController.editMessageText(chatId, messageIdStorageService.getMessageId(chatId), "❌ Создание поста отменено");
            try {
                Thread.sleep(2000);
            } catch (InterruptedException e) {
                throw new RuntimeException(e);
            }
            sendMainMenu(chatId);
            return;
        }

        if (data.startsWith("POSTS")) {
            if (postViewSessionManager.hasSession(chatId)) {
                postViewSessionManager.clearSession(chatId, messageController);
            }
            List<List<Map<String, Object>>> keyboard = List.of(
                    List.of(
                            messageController.button("👀 Просмотр постов", "SHOW_POST:" + 0)
                    ),
                    List.of(
                            messageController.button("📝 Добавить пост", "ADD_POST")
                    ),
                    List.of(
                            messageController.button("📥 Парсинг поста", "PARSE_POST")
                    ),
                    List.of(
                            messageController.button("🔙 Назад в меню", "MAIN_MENU")
                    )
            );
            if (messageIdStorageService.hasMessageId(chatId)) {
                messageController.editMessageTextAndKeyboard(chatId, messageIdStorageService.getMessageId(chatId), "Управление постами:", keyboard);
            } else {
                messageIdStorageService.saveMessageId(chatId, messageController.sendMessageWithKeyboard(chatId,  "Управление постами:", keyboard));
            }
            return;
        }

        if (data.startsWith("DONE_DELETION_POST")) {
            postService.deletePost(chatId);
            return;
        }

        if (data.startsWith("CANCEL_DELETION_POST:")) {
            int postId = Integer.parseInt(data.split(":")[1]);
            postViewSessionManager.getOrCreateSession(chatId).setCurrentIndex(postId);
            postService.showPosts(chatId, postId);
            return;
        }

        if (data.startsWith("DELETE_POST:")) {
            long postId = Long.parseLong(data.split(":")[1]);
            postService.askForDeletion(postId, chatId);
            return;
        }

        if (data.startsWith("PUBLISH_POST:")) {
            long postId = Long.parseLong(data.split(":")[1]);
            postService.askForPublishing(postId, chatId);
            return;
        }

        if (data.startsWith("DONE_PUBLISHING_POST")) {
            postService.publishPost(chatId);
            return;
        }

        if (data.startsWith("EDIT_POST:")) {
            long postId = Long.parseLong(data.split(":")[1]);
            postEditService.startEditingPost(postId, chatId);
            return;
        }

        if (data.startsWith("EDIT_TEXT")) {
            postEditService.editPostText(chatId);
            return;
        }

        if (data.startsWith("SHOW_MEDIA_POST:")) {
            postEditService.showPostMedia(chatId, Integer.parseInt(data.split(":")[1]));
            return;
        }

        if (data.startsWith("CONTINUE_EDITING")) {
            postEditService.showMainMenuEditing(chatId);
            return;
        }

        if (data.startsWith("EDIT_POST_MEDIA")) {
            postEditService.editMedia(chatId, Integer.parseInt(data.split(":")[1]));
            return;
        }

        if (data.startsWith("DELETE_POST_MEDIA")) {
            postEditService.deleteMedia(chatId, Integer.parseInt(data.split(":")[1]));
            return;
        }

        messageController.sendMessage(chatId, "Неизвестная команда:" + data);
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

            if (globalSessionManager.hasSession(update.getMessage().getChat().getId())) {
                PostCreationSession session = globalSessionManager.getSession(update.getMessage().getChat().getId(), PostCreationSession.class).orElse(null);
                if (session == null) return;
                if (session.isWaitingForMedia()) {
                    System.out.println("бот зашел в метод обработки медиа");
                    createPostService.media(update.getMessage());
                    return;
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