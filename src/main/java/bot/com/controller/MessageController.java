package bot.com.controller;

import bot.com.config.BotConfig;
import bot.com.model.TelegramUpdate;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.Getter;
import org.jetbrains.annotations.NotNull;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;

@Service
public class MessageController {
    private final BotConfig botConfig;
    private final RestTemplate restTemplate;
    private static final Logger logger = LoggerFactory.getLogger(WebhookController.class);
    @Getter
    private final Map<Long, CompletableFuture<TelegramUpdate.Message>> waitingUsers = new HashMap<>();

    public MessageController(BotConfig botConfig, RestTemplate restTemplate) {
        this.botConfig = botConfig;
        this.restTemplate = restTemplate;
    }

    public Long sendMessage(long chatId, String text) {
        if (text == null || text.trim().isEmpty()) {
            logger.warn("\uD83D\uDD34 Пустое сообщение, отправка отменена");
            return null;
        }

        String url = "https://api.telegram.org/bot" + botConfig.getBotToken() + "/sendMessage";
        Map<String, Object> request = Map.of(
                "chat_id", chatId,
                "text", text
        );

        Map<String, Object> body = sendTelegramRequest(url, request);
        return extractMessageId(body);
    }

    public List<Long> sendMessage(long chatId, List<String> photoIds, List<String> videoIds, String caption) {
        String url = "https://api.telegram.org/bot" + botConfig.getBotToken() + "/sendMediaGroup";

        if (videoIds.isEmpty() && photoIds.isEmpty()) {
            return List.of(sendMessage(chatId, caption));
        }

        List<Map<String, Object>> media = getMaps(photoIds, videoIds, caption);

        Map<String, Object> json = Map.of(
                "chat_id", chatId,
                "media", media
        );

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        HttpEntity<Map<String, Object>> request = new HttpEntity<>(json, headers);

        try {
            ResponseEntity<String> response = restTemplate.postForEntity(url, request, String.class);
            return extractMessageIdsFromMediaGroup(response.getBody());
        } catch (Exception e) {
            logger.error("\uD83D\uDD34 Ошибка при отправке media_group", e);
            return List.of();
        }
    }

    @NotNull
    private static List<Map<String, Object>> getMaps(List<String> photoIds, List<String> videoIds, String caption) {
        List<Map<String, Object>> media = new ArrayList<>();
        int index = 0;

        for (String id : photoIds) {
            Map<String, Object> item = new HashMap<>();
            item.put("type", "photo");
            item.put("media", id);
            if (index++ == 0 && caption != null && !caption.isBlank()) {
                item.put("caption", caption);
                item.put("parse_mode", "HTML");
            }
            media.add(item);
        }

        for (String id : videoIds) {
            Map<String, Object> item = new HashMap<>();
            item.put("type", "video");
            item.put("media", id);
            if (index++ == 0 && caption != null && !caption.isBlank()) {
                item.put("caption", caption);
                item.put("parse_mode", "HTML");
            }
            media.add(item);
        }
        return media;
    }

    public long sendMessageWithKeyboard(long chatId, String text, List<List<Map<String, Object>>> keyboard) {
        String url = "https://api.telegram.org/bot" + botConfig.getBotToken() + "/sendMessage";
        Map<String, Object> replyMarkup = Map.of("inline_keyboard", keyboard);
        Map<String, Object> request = Map.of(
                "chat_id", chatId,
                "text", text,
                "reply_markup", replyMarkup
        );

        Map<String, Object> body = sendTelegramRequest(url, request);
        return extractMessageId(body);
    }

    public void editMessageTextAndKeyboard(long chatId, long messageId, String newText, List<List<Map<String, Object>>> newKeyboard) {
        String url = "https://api.telegram.org/bot" + botConfig.getBotToken() + "/editMessageText";
        Map<String, Object> request = new HashMap<>();
        request.put("chat_id", chatId);
        request.put("message_id", messageId);
        request.put("text", newText);
        if (newKeyboard != null) {
            request.put("reply_markup", Map.of("inline_keyboard", newKeyboard));
        }
        sendTelegramRequest(url, request);
    }

    public void editMessageText(long chatId, long messageId, String newText) {
        String url = "https://api.telegram.org/bot" + botConfig.getBotToken() + "/editMessageText";
        Map<String, Object> request = Map.of(
                "chat_id", chatId,
                "message_id", messageId,
                "text", newText
        );
        sendTelegramRequest(url, request);
    }

    public void deleteMessage(long chatId, long messageId) {
        String url = "https://api.telegram.org/bot" + botConfig.getBotToken() + "/deleteMessage";
        Map<String, Object> request = Map.of(
                "chat_id", chatId,
                "message_id", messageId
        );
        sendTelegramRequest(url, request);
    }

    public void waitForMessage(long chatId, Consumer<TelegramUpdate.Message> callback) {
        CompletableFuture<TelegramUpdate.Message> future = new CompletableFuture<>();
        waitingUsers.put(chatId, future);
        future.thenAccept(message -> {
            waitingUsers.remove(chatId);
            callback.accept(message);
        });
    }

    public void receiveMessage(TelegramUpdate update) {
        long chatId = update.getMessage().getChat().getId();
        if (waitingUsers.containsKey(chatId)) {
            CompletableFuture<TelegramUpdate.Message> future = waitingUsers.get(chatId);
            future.complete(update.getMessage());
            waitingUsers.remove(chatId);
        }
    }

    public Map<String, Object> button(String text, String callbackData) {
        return Map.of("text", text, "callback_data", callbackData);
    }

    private Map<String, Object> sendTelegramRequest(String url, Map<String, Object> request) {
        try {
            ResponseEntity<Map<String, Object>> response = restTemplate.postForEntity(
                    url,
                    request,
                    (Class<Map<String, Object>>) (Class<?>) Map.class
            );
            return response.getBody();
        } catch (Exception e) {
            logger.error("\uD83D\uDD34 Ошибка при отправке запроса в Telegram API", e);
            return null;
        }
    }

    private Long extractMessageId(Map<String, Object> body) {
        if (body == null) {
            logger.warn("Пустой ответ от Telegram API");
            return -1L;
        }
        Object resultObj = body.get("result");
        if (resultObj instanceof Map<?, ?> resultMap && resultMap.get("message_id") instanceof Number messageId) {
            return messageId.longValue();
        }
        logger.warn("Не удалось извлечь message_id из ответа Telegram API: {}", body);
        return -1L;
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
            logger.error("\uD83D\uDD34 Ошибка при разборе message_ids из media_group", e);
        }
        return ids;
    }
}
