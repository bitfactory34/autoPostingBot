package bot.com.service;


import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import com.google.gson.JsonObject;

import bot.com.model.UserMessage;
import bot.com.repository.UserMessageRepository;

import java.util.*;

@Service
public class PostScheduler {

    private final BotConfigService botConfigService;
    private final UserMessageRepository messageRepository;
    private final RestTemplate restTemplate = new RestTemplate();

    @Value("${telegram.bot.chatId}")
    private long CHAT_ID;

    public PostScheduler(BotConfigService botConfigService, UserMessageRepository messageRepository) {
        this.botConfigService = botConfigService;
        this.messageRepository = messageRepository;
    }

    @Scheduled(fixedRate = 600000)
    public void checkAndPost() {
        long lastPostTime = botConfigService.getLastPostTime();
        long postInterval = botConfigService.getPostInterval();
        long currentTime = System.currentTimeMillis();

        if (currentTime - lastPostTime >= postInterval) {
            scheduleNextPost();
        }
    }

    private void scheduleNextPost() {
        Optional<UserMessage> optionalPost = messageRepository.findFirstByOrderByIdAsc(); // Берём самый старый пост
        if (optionalPost.isEmpty()) {
            sendMessage(botConfigService.getChatId(), "📭 Нет доступных постов для публикации.");
            System.out.println("📭 Нет доступных постов для публикации.");
            return;
        }

        UserMessage nextPost = optionalPost.get();
        notifyAdminBeforePost(nextPost);
    }

    private void notifyAdminBeforePost(UserMessage post) {
        long adminChatId = botConfigService.getAdminChatId();
        String message = "⚠ Внимание! Пост (ID: " + post.getId() + ") сейчас будет опубликован.\n\n"
                + "📄 Текст: " + post.getText();

        if (post.getPhotoFileId() != null) {
            message += "\n🖼 Есть фото";
        }
        if (post.getVideoFileId() != null) {
            message += "\n🎥 Есть видео";
        }

        sendMessage(adminChatId, message);
        publishPost(post);

    }

    private void publishPost(UserMessage post) {
        sendPost(CHAT_ID, post.getText(), post.getPhotoFileId(), post.getVideoFileId());

        botConfigService.updateLastPostTime(System.currentTimeMillis());
        messageRepository.delete(post); // Удаляем пост после публикации
    }

    private void sendPost(long chatId, String text, String photoFileId, String videoFileId) {
        if (videoFileId != null) {
            sendVideo(chatId, videoFileId, text);
        } else if (photoFileId != null) {
            sendPhoto(chatId, photoFileId, text);
        } else {
            sendMessage(chatId, text);
        }
    }

    private void sendVideo(long chatId, String fileId, String caption) {
        String url = "https://api.telegram.org/bot" + botConfigService.getBotToken() + "/sendVideo";

        JsonObject json = new JsonObject();
        json.addProperty("chat_id", chatId);
        json.addProperty("video", fileId);
        json.addProperty("caption", caption);

        restTemplate.postForObject(url, json.toString(), String.class);
    }

    private void sendMessage(long chatId, String text) {
        System.out.println("📩 Попытка отправить сообщение:");
        System.out.println("➡ chatId: " + chatId);
        System.out.println("➡ text: \"" + text + "\"");

        if (text == null || text.trim().isEmpty()) {
            System.err.println("❌ Ошибка: Пустое сообщение. Отправка отменена.");
            return;
        }

        try {
            String url = "https://api.telegram.org/bot" + botConfigService.getBotToken() + "/sendMessage";

            // Используем HashMap вместо JsonObject
            HashMap<String, Object> json = new HashMap<>();
            json.put("chat_id", chatId);
            json.put("text", text);

            // Отправляем JSON в Telegram
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            HttpEntity<Map<String, Object>> request = new HttpEntity<>(json, headers);

            ResponseEntity<String> response = restTemplate.postForEntity(url, request, String.class);

            System.out.println("✅ Ответ от Telegram: " + response.getBody());

        } catch (Exception e) {
            System.err.println("❌ Ошибка при отправке сообщения: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private void sendPhoto(long chatId, String fileId, String caption) {
        String url = "https://api.telegram.org/bot" + botConfigService.getBotToken() + "/sendPhoto";

        JsonObject json = new JsonObject();
        json.addProperty("chat_id", chatId);
        json.addProperty("photo", fileId);
        json.addProperty("caption", caption);

        restTemplate.postForObject(url, json.toString(), String.class);
    }
}
