package bot.com.service;

import bot.com.model.TelegramUpdate;
import bot.com.session.PostSessionManager;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;


import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;

@Service
public class TelegramBotService {

    private final MessageService messageService;
    private final AdminService adminService;
    private final BotConfigService botConfigService;
    private final PostSessionManager postSessionManager;
    private final Set<Long> usersWithKeyboard = new HashSet<>();

    public TelegramBotService(MessageService messageService, AdminService adminService, BotConfigService botConfigService, PostSessionManager postSessionManager) {
        this.messageService = messageService;
        this.adminService = adminService;
        this.botConfigService = botConfigService;
        this.postSessionManager = postSessionManager;
    }

    private void handleCallback(TelegramUpdate.CallbackQuery query) {
        String data = query.getData();
        long userId = query.getFrom().getId();

        if (data.startsWith("DELETE_POST:")) {
            long postId = Long.parseLong(data.split(":")[1]);
            adminService.deletePost(postId, userId);
        }

        if (data.startsWith("PUBLISH_NOW:")) {
            long postId = Long.parseLong(data.split(":")[1]);
            adminService.publishNow(postId, userId);
        }

        if (data.startsWith("EDIT_POST:")) {
            long postId = Long.parseLong(data.split(":")[1]);
//            adminService.startEditingPost(postId, userId);
        }

        // и т.д. — можно расширять для других действий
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
            if (update.getMessage().getChat().getId() != botConfigService.getAdminChatId()) {
                messageService.sendMessage(update.getMessage().getChat().getId(), "Вы не являетесь админом");
            }

            if (update.getMessage().getText() == null && update.getMessage().getCaption() != null)
                update.getMessage().setText(update.getMessage().getCaption());

            if (postSessionManager.hasSession(update.getMessage().getChat().getId())) {
                if (update.getMessage().getText() != null) {
                    if (update.getMessage().getText().startsWith("/done")) {
                        adminService.handleDoneCommandWithCreation(update.getMessage().getChat().getId());
                        return;
                    }
                }
                System.out.println("бот зашел в метод обработки медиа");
                adminService.handleMediaMessage(update);
            }

            if (update.getMessage() != null && update.getMessage().getText() != null) {
                String command = update.getMessage().getText().trim();
                long chatId = update.getMessage().getChat().getId();

                if (messageService.getWaitingUsers().containsKey(chatId)) {
                    messageService.receiveMessage(update); // Если бот ждет сообщение, передаем его в receiveMessage()
                    return;
                }
                if (command.startsWith("➕ Добавить пост")) {
                    adminService.startPostCreation(chatId);
                } else if (command.startsWith("/start")) {
                    messageService.sendStartKeyboard(update.getMessage().getChat().getId());
                } else if (command.startsWith("📋 Список постов")) {
                    adminService.listAllPosts(chatId);
                } else {
                    messageService.sendMessage(chatId, "❌ Неизвестная команда.");
                }
            }
        }
    }
}
