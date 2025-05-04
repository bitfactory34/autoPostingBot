package bot.com.controller;

import bot.com.callbackDispatcher.CallbackDispatcher;
import bot.com.repository.AdminRepository;
import bot.com.service.CreatePostService;
import bot.com.service.MainMenuService;
import bot.com.service.MessageIdStorageService;
import bot.com.session.GlobalSessionManager;
import bot.com.session.PostCreationSession;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import bot.com.model.TelegramUpdate;

import java.util.*;

@RestController
@RequestMapping("/webhook")
public class WebhookController {

    private final MessageController messageController;
    private final CallbackDispatcher callbackDispatcher;

    private final CreatePostService createPostService;

    private final GlobalSessionManager globalSessionManager;

    private final AdminRepository adminRepository;
    private final MainMenuService mainMenuService;

    public WebhookController(MessageController messageController, CallbackDispatcher callbackDispatcher, CreatePostService createPostService, GlobalSessionManager globalSessionManager, AdminRepository adminRepository, MainMenuService mainMenuService) {
        this.messageController = messageController;
        this.callbackDispatcher = callbackDispatcher;
        this.createPostService = createPostService;
        this.globalSessionManager = globalSessionManager;
        this.adminRepository = adminRepository;
        this.mainMenuService = mainMenuService;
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
        callbackDispatcher.dispatch(chatId, data);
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

            if (update.getMessage().getText() == null && update.getMessage().getCaption() != null) update.getMessage().setText(update.getMessage().getCaption());

            if (messageController.getWaitingUsers().containsKey(update.getMessage().getChat().getId())) {
                System.out.println("бот ждет сообщение");
                messageController.receiveMessage(update); // Если бот ждет сообщение, передаем его в receiveMessage()
                return;
            }
            if (globalSessionManager.hasSession(update.getMessage().getChat().getId())) {
                PostCreationSession session = globalSessionManager.getSession(update.getMessage().getChat().getId(), PostCreationSession.class).orElse(null);
                if (session == null) return;
                if (session.isWaitingForMedia()) {
                    System.out.println("бот зашел в метод обработки медиа");
                    createPostService.media(update.getMessage());
                    return;
                }
            }


            if (update.getMessage().getText() != null) {
                String command = update.getMessage().getText().trim();
                long chatId = update.getMessage().getChat().getId();

                if (command.startsWith("/start")) {
                    mainMenuService.sendMainMenu(chatId);
                }
            }
        }
    }
}