package bot.com.controller;

import bot.com.config.BotConfig;
import bot.com.model.TelegramUpdate;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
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
public class MessageController {
    private final BotConfig botConfig;
    private final RestTemplate restTemplate;
    @Getter
    private final Map<Long, CompletableFuture<TelegramUpdate.Message>> waitingUsers = new HashMap<>();

    public MessageController(BotConfig botConfig, RestTemplate restTemplate) {
        this.botConfig = botConfig;
        this.restTemplate = restTemplate;
    }


    public Long sendMessage(long chatId, String text) {
        System.out.println("📩 Отправка сообщения:");
        System.out.println("➡ chatId: " + chatId);
        System.out.println("➡ text: \"" + text + "\"");

        if (text == null || text.trim().isEmpty()) {
            System.err.println("❌ Ошибка: Пустое сообщение. Отправка отменена.");
            return null;
        }

        try {
            String url = "https://api.telegram.org/bot" + botConfig.getBotToken() + "/sendMessage";

            Map<String, Object> json = new HashMap<>();
            json.put("chat_id", chatId);
            json.put("text", text);

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            HttpEntity<Map<String, Object>> request = new HttpEntity<>(json, headers);

            ResponseEntity<String> response = new RestTemplate().postForEntity(url, request, String.class);

            System.out.println("✅ Ответ от Telegram: " + response.getBody());

            // Извлекаем message_id из JSON-ответа
            if (response.getBody() != null) {
                ObjectMapper mapper = new ObjectMapper();
                JsonNode root = mapper.readTree(response.getBody());
                return root.path("result").path("message_id").asLong();
            }
        } catch (Exception e) {
            System.err.println("❌ Ошибка при отправке сообщения: " + e.getMessage());
            e.printStackTrace();
        }
        return null;
    }
    public List<Long> sendMessage(long chatId, List<String> photoIds, List<String> videoIds, String caption) {
        String url = "https://api.telegram.org/bot" + botConfig.getBotToken() + "/sendMediaGroup";

        if (videoIds.isEmpty() && photoIds.isEmpty()) {
            return List.of(sendMessage(chatId, caption));
        }

        List<Map<String, Object>> media = new ArrayList<>();
        int index = 0;

        for (String id : photoIds) {
            Map<String, Object> item = new HashMap<>();
            item.put("type", "photo");
            item.put("media", id);

            if (index == 0 && caption != null && !caption.isBlank()) {
                item.put("caption", caption);
                item.put("parse_mode", "HTML");
            }

            media.add(item);
            index++;
        }

        for (String id : videoIds) {
            Map<String, Object> item = new HashMap<>();
            item.put("type", "video");
            item.put("media", id);
            if (index == 0 && caption != null && !caption.isBlank()) {
                item.put("caption", caption);
                item.put("parse_mode", "HTML");
            }
            media.add(item);
            index++;
        }

        Map<String, Object> json = new HashMap<>();
        json.put("chat_id", chatId);
        json.put("media", media);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        HttpEntity<Map<String, Object>> request = new HttpEntity<>(json, headers);

        try {
            ResponseEntity<String> response = restTemplate.postForEntity(url, request, String.class);

            // Получим message_ids из ответа
            return extractMessageIdsFromMediaGroup(response.getBody());
        } catch (Exception e) {
            System.err.println("❌ Ошибка при отправке media_group: " + e.getMessage());
            return List.of();
        }
    }


    public void waitForMessage(long chatId, Consumer<TelegramUpdate.Message> callback) {
        CompletableFuture<TelegramUpdate.Message> future = new CompletableFuture<>();
        waitingUsers.put(chatId, future);

        future.thenAccept(message -> {
            waitingUsers.remove(chatId);
            callback.accept(message); // Передаём всё сообщение
        });
    }
    public void receiveMessage(TelegramUpdate update) {
        long chatId = update.getMessage().getChat().getId();

        if (waitingUsers.containsKey(chatId)) {
            CompletableFuture<TelegramUpdate.Message> future = waitingUsers.get(chatId);
            future.complete(update.getMessage()); // Передаём целиком
            waitingUsers.remove(chatId);
        }
    }


    public long sendMessageWithKeyboard(long chatId, String text, List<List<Map<String, Object>>> keyboard) {
        String url = "https://api.telegram.org/bot" + botConfig.getBotToken() + "/sendMessage";

        Map<String, Object> replyMarkup = new HashMap<>();
        replyMarkup.put("inline_keyboard", keyboard);

        Map<String, Object> request = new HashMap<>();
        request.put("chat_id", chatId);
        request.put("text", text);
        request.put("reply_markup", replyMarkup);

        try {
            ResponseEntity<Map> response = restTemplate.postForEntity(url, request, Map.class);
            Map<String, Object> body = response.getBody();
            if (body != null && body.containsKey("result")) {
                Map<String, Object> result = (Map<String, Object>) body.get("result");
                return ((Number) result.get("message_id")).longValue();
            }
        } catch (Exception e) {
            System.err.println("❌ Ошибка при отправке сообщения с клавиатурой: " + e.getMessage());
        }

        return -1;
    }
    public void editMessageTextAndKeyboard(long chatId, long messageId, String newText, List<List<Map<String, Object>>> newKeyboard) {
        String url = "https://api.telegram.org/bot" + botConfig.getBotToken() + "/editMessageText";

        Map<String, Object> body = new HashMap<>();
        body.put("chat_id", chatId);
        body.put("message_id", messageId);
        body.put("text", newText); // просто текст — без HTML и Markdown
        if (newKeyboard != null) {
            body.put("reply_markup", Map.of("inline_keyboard", newKeyboard));
        }

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        HttpEntity<Map<String, Object>> request = new HttpEntity<>(body, headers);

        try {
            restTemplate.postForEntity(url, request, String.class);
            System.out.println("✅ Текст и клавиатура обновлены без форматирования");
        } catch (Exception e) {
            System.err.println("❌ Ошибка при редактировании: " + e.getMessage());
        }
    }
    public void editMessageText(long chatId, long messageId, String newText) {
        String url = "https://api.telegram.org/bot" + botConfig.getBotToken() + "/editMessageText";

        Map<String, Object> json = new HashMap<>();
        json.put("chat_id", chatId);
        json.put("message_id", messageId);
        json.put("text", newText);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        HttpEntity<Map<String, Object>> request = new HttpEntity<>(json, headers);

        try {
            restTemplate.postForEntity(url, request, String.class);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }


    public void deleteMessage(long chatId, long messageId) {
        String url = "https://api.telegram.org/bot" + botConfig.getBotToken() + "/deleteMessage";

        Map<String, Object> request = new HashMap<>();
        request.put("chat_id", chatId);
        request.put("message_id", messageId);

        try {
            restTemplate.postForObject(url, request, String.class);
            System.out.println("🗑 Удалено сообщение (ID: " + messageId + ")");
        } catch (Exception e) {
            System.err.println("❌ Ошибка при удалении сообщения: " + e.getMessage());
        }
    }

    //убрать в будущем
    public void sendKeyboard(long chatId, String text, List<String> buttons) {
        String url = "https://api.telegram.org/bot" + botConfig.getBotToken() + "/sendMessage";

        // Каждая кнопка — на отдельной строке
        List<List<String>> keyboard = buttons.stream()
                .map(List::of)
                .toList();

        Map<String, Object> replyMarkup = new HashMap<>();
        replyMarkup.put("keyboard", keyboard);
        replyMarkup.put("resize_keyboard", true);
        replyMarkup.put("one_time_keyboard", false);

        Map<String, Object> request = new HashMap<>();
        request.put("chat_id", chatId);
        request.put("text", text);
        request.put("reply_markup", replyMarkup);

        restTemplate.postForObject(url, request, String.class);
    }
    public void removeReplyKeyboard(long chatId, String text) {
        String url = "https://api.telegram.org/bot" + botConfig.getBotToken() + "/sendMessage";

        Map<String, Object> replyMarkup = Map.of(
                "remove_keyboard", true
        );

        Map<String, Object> request = new HashMap<>();
        request.put("chat_id", chatId);
        request.put("text", text);
        request.put("reply_markup", replyMarkup);

        restTemplate.postForObject(url, request, String.class);
    }


    public Map<String, Object> button(String text, String callbackData) {
        Map<String, Object> btn = new HashMap<>();
        btn.put("text", text);
        btn.put("callback_data", callbackData);
        return btn;
    }
    private List<Long> extractMessageIdsFromMediaGroup(String responseBody) {
        List<Long> ids = new ArrayList<>();
        try {
            JsonNode root = new ObjectMapper().readTree(responseBody);
            if (root.has("result")) {
                for (JsonNode message : root.get("result")) {
                    ids.add(message.get("message_id").asLong());
                }
            }
        } catch (Exception e) {
            System.err.println("❌ Ошибка при разборе message_ids: " + e.getMessage());
        }
        return ids;
    }
}
