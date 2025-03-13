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
    private final RestTemplate restTemplate;
    private final PostSessionManager postSessionManager;
    private final Set<Long> usersWithKeyboard = new HashSet<>();

    public TelegramBotService(MessageService messageService, AdminService adminService, BotConfigService botConfigService, RestTemplate restTemplate, PostSessionManager postSessionManager) {
        this.messageService = messageService;
        this.adminService = adminService;
        this.botConfigService = botConfigService;
        this.restTemplate = restTemplate;
        this.postSessionManager = postSessionManager;
    }

    public void sendStartKeyboard(long chatId) {
        usersWithKeyboard.add(chatId);
        String url = "https://api.telegram.org/bot" + botConfigService.getBotToken() + "/sendMessage";

        Map<String, Object> json = new HashMap<>();
        json.put("chat_id", chatId);
        json.put("text", "выберете действие");

        // Обычная клавиатура (Reply Keyboard)
        Map<String, Object> keyboard = new HashMap<>();
        keyboard.put("keyboard", List.of(
                List.of(Map.of("text", "➕ Добавить пост")),
                List.of(Map.of("text", "✏ Редактировать пост")),
                List.of(Map.of("text", "🖼 Изменить фото")),
                List.of(Map.of("text", "🎥 Изменить видео")),
                List.of(Map.of("text", "📋 Список постов"))
        ));
        keyboard.put("resize_keyboard", true);

        json.put("keyboard", keyboard);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        HttpEntity<Map<String, Object>> request = new HttpEntity<>(json, headers);

        try {
            restTemplate.postForEntity(url, request, String.class);
            System.out.println("✅ Обычная клавиатура с командами отправлена.");
        } catch (Exception e) {
            System.err.println("❌ Ошибка при отправке клавиатуры: " + e.getMessage());
            e.printStackTrace();
        }
    }

    // ✅ Обработка команд
    public void processUpdate(TelegramUpdate update) {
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
                        adminService.handleDoneCommand(update.getMessage().getChat().getId());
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
                } else if (command.startsWith("📋 Список постов")) {
                    adminService.listAllPosts(chatId);
                } else {
                    messageService.sendMessage(chatId, "❌ Неизвестная команда.");
                }
            }
        }
    }
}
