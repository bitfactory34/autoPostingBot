package bot.com.service;

import bot.com.model.TelegramUpdate;
import lombok.Getter;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;


@Service
public class MessageService {
    private final BotConfigService botConfigService;
    private final RestTemplate restTemplate;
    @Getter
    private final Map<Long, CompletableFuture<TelegramUpdate.Message>> waitingUsers = new HashMap<>();

    public MessageService(BotConfigService botConfigService, RestTemplate restTemplate) {
        this.botConfigService = botConfigService;
        this.restTemplate = restTemplate;
    }

    public Map<String, Object> button(String text, String callbackData) {
        Map<String, Object> btn = new HashMap<>();
        btn.put("text", text);
        btn.put("callback_data", callbackData);
        return btn;
    }

    // ✅ Отправка сообщений пользователям
    public void sendMessage(long chatId, String text) {
        System.out.println("📩 Отправка сообщения:");
        System.out.println("➡ chatId: " + chatId);
        System.out.println("➡ text: \"" + text + "\"");

        if (text == null || text.trim().isEmpty()) {
            System.err.println("❌ Ошибка: Пустое сообщение. Отправка отменена.");
            return;
        }

        try {
            String url = "https://api.telegram.org/bot" + botConfigService.getBotToken() + "/sendMessage";

            Map<String, Object> json = new HashMap<>();
            json.put("chat_id", chatId);
            json.put("text", text);

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            HttpEntity<Map<String, Object>> request = new HttpEntity<>(json, headers);

            ResponseEntity<String> response = new RestTemplate().postForEntity(url, request, String.class);

            System.out.println("✅ Ответ от Telegram: " + response.getBody());

        } catch (Exception e) {
            System.err.println("❌ Ошибка при отправке сообщения: " + e.getMessage());
            e.printStackTrace();
        }
    }

    // ✅ Ожидание сообщения от пользователя
    public void waitForMessage(long chatId, Consumer<TelegramUpdate.Message> callback) {
        CompletableFuture<TelegramUpdate.Message> future = new CompletableFuture<>();
        waitingUsers.put(chatId, future);

        future.thenAccept(message -> {
            waitingUsers.remove(chatId);
            callback.accept(message); // Передаём всё сообщение
        });
    }

    // ✅ Получение сообщения от пользователя
    public void receiveMessage(TelegramUpdate update) {
        long chatId = update.getMessage().getChat().getId();

        if (waitingUsers.containsKey(chatId)) {
            CompletableFuture<TelegramUpdate.Message> future = waitingUsers.get(chatId);
            future.complete(update.getMessage()); // Передаём целиком
            waitingUsers.remove(chatId);
        }
    }

    public void sendOneTimeKeyboard(long chatId, String text, List<String> buttons) {
        String url = "https://api.telegram.org/bot" + botConfigService.getBotToken() + "/sendMessage";

        // Каждая кнопка — на отдельной строке
        List<List<String>> keyboard = buttons.stream()
                .map(List::of)
                .toList();

        Map<String, Object> replyMarkup = new HashMap<>();
        replyMarkup.put("keyboard", keyboard);
        replyMarkup.put("resize_keyboard", true);
        replyMarkup.put("one_time_keyboard", true); // <- одноразовая клавиатура

        Map<String, Object> request = new HashMap<>();
        request.put("chat_id", chatId);
        request.put("text", text);
        request.put("reply_markup", replyMarkup);

        restTemplate.postForObject(url, request, String.class);
    }

    public void sendMessageWithKeyboard(long chatId, String text, List<List<Map<String, Object>>> keyboard) {
        String url = "https://api.telegram.org/bot" + botConfigService.getBotToken() + "/sendMessage";

        Map<String, Object> replyMarkup = new HashMap<>();
        replyMarkup.put("inline_keyboard", keyboard);

        Map<String, Object> request = new HashMap<>();
        request.put("chat_id", chatId);
        request.put("text", text);
        request.put("reply_markup", replyMarkup);

        restTemplate.postForObject(url, request, String.class);
    }

    public void sendMediaGroup(long chatId, List<String> photoIds, List<String> videoIds, String caption) {
        String url = "https://api.telegram.org/bot" + botConfigService.getBotToken() + "/sendMediaGroup";


//        if ((photoIds == null || photoIds.isEmpty()) || (videoIds == null || videoIds.isEmpty())) {
//            sendMessage(chatId, caption);
//            return;
//        }

        List<Map<String, Object>> media = new ArrayList<>();

        for (String id : photoIds) {
            Map<String, Object> item = new HashMap<>();
            item.put("type", "photo");
            item.put("media", id);
            media.add(item);
        }

        for (String id : videoIds) {
            Map<String, Object> item = new HashMap<>();
            item.put("type", "video");
            item.put("media", id);
            media.add(item);
        }

        if (media.isEmpty()) return;

        if (caption != null && !caption.isBlank()) {
            media.getFirst().put("caption", caption);
            media.getFirst().put("parse_mode", "HTML");
        }

        Map<String, Object> request = new HashMap<>();
        request.put("chat_id", chatId);
        request.put("media", media);

        restTemplate.postForObject(url, request, String.class);
    }

    public void sendStartKeyboard(long chatId) {
        String url = "https://api.telegram.org/bot" + botConfigService.getBotToken() + "/sendMessage";

        Map<String, Object> json = new HashMap<>();
        json.put("chat_id", chatId);
        json.put("text", "Выберете действие, для работы с постами: ");

        // Обычная клавиатура (Reply Keyboard)
        Map<String, Object> keyboard = new HashMap<>();
        keyboard.put("keyboard", List.of(
                List.of(Map.of("text", "➕ Добавить пост")),
                List.of(Map.of("text", "📋 Список постов"))
        ));
        keyboard.put("resize_keyboard", true);

        json.put("reply_markup", keyboard);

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

    public void removeReplyKeyboard(long chatId, String text) {
        String url = "https://api.telegram.org/bot" + botConfigService.getBotToken() + "/sendMessage";

        Map<String, Object> replyMarkup = Map.of(
                "remove_keyboard", true
        );

        Map<String, Object> request = new HashMap<>();
        request.put("chat_id", chatId);
        request.put("text", text);
        request.put("reply_markup", replyMarkup);

        restTemplate.postForObject(url, request, String.class);
    }

}
