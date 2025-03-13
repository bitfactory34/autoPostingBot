package bot.com.service;


import bot.com.repository.PostRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import com.google.gson.JsonObject;

import bot.com.model.Post;

import java.util.*;

@Service
public class PostScheduler {

    private final BotConfigService botConfigService;
    private final PostRepository messageRepository;
    private final RestTemplate restTemplate = new RestTemplate();
    private final MessageService messageService;

    public PostScheduler(BotConfigService botConfigService, PostRepository messageRepository, MessageService messageService) {
        this.botConfigService = botConfigService;
        this.messageRepository = messageRepository;
        this.messageService = messageService;
    }

    @Scheduled(fixedRate = 600000000)
    public void checkAndPost() {
        long lastPostTime = botConfigService.getLastPostTime();
        long postInterval = botConfigService.getPostInterval();
        long currentTime = System.currentTimeMillis();

        if (currentTime - lastPostTime >= postInterval) {
            scheduleNextPost();
        }
    }

    private void scheduleNextPost() {
        Optional<Post> optionalPost = messageRepository.findFirstByOrderByIdAsc(); // Берём самый старый пост
        if (optionalPost.isEmpty()) {
            messageService.sendMessage(botConfigService.getAdminChatId(), "📭 Нет доступных постов для публикации.");
            System.out.println("📭 Нет доступных постов для публикации.");
            return;
        }

        Post nextPost = optionalPost.get();
        notifyAdminBeforePost(nextPost);
    }

    private void notifyAdminBeforePost(Post post) {
        long adminChatId = botConfigService.getAdminChatId();
        String message = "⚠ Внимание! Пост (ID: " + post.getId() + ") сейчас будет опубликован.\n\n"
                + "📄 Текст: " + post.getText();


        messageService.sendMessage(adminChatId, message);
        publishPost(post);

    }

    private void publishPost(Post post) {
//        sendPost(botConfigService.getChatId(), post.getText(), post.getPhotoFileId(), post.getVideoFileId());

        botConfigService.updateLastPostTime(System.currentTimeMillis());
        messageRepository.delete(post); // Удаляем пост после публикации
    }

    private void sendPost(long chatId, String text, String photoFileId, String videoFileId) {
        if (videoFileId != null) {
            sendVideo(chatId, videoFileId, text);
        } else if (photoFileId != null) {
            sendPhoto(chatId, text, photoFileId);
        } else {
            messageService.sendMessage(chatId, text);
        }
    }

    private boolean checkPostFileId(String fileId) {
        if (fileId == null || fileId.isEmpty()) {
            System.err.println("❌ Ошибка: file_id фото отсутствует.");
            return false;
        }

        return true;
    }

    public void sendVideo(long chatId, String videoFileId, String caption) {
        System.out.println("🎥 Отправка видео:");
        System.out.println("➡ chatId: " + chatId);
        System.out.println("➡ videoFileId: " + videoFileId);
        System.out.println("➡ caption: " + caption);

        if (!checkPostFileId(videoFileId)) {
            return;
        }

        try {
            String url = "https://api.telegram.org/bot" + botConfigService.getBotToken() + "/sendVideo";

            Map<String, Object> json = new HashMap<>();
            json.put("chat_id", chatId);
            json.put("video", videoFileId); // Используем file_id видео
            if (caption != null && !caption.isEmpty()) {
                json.put("caption", caption);
            }

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            HttpEntity<Map<String, Object>> request = new HttpEntity<>(json, headers);

            ResponseEntity<String> response = restTemplate.postForEntity(url, request, String.class);
            System.out.println("✅ Видео успешно отправлено: " + response.getBody());

        } catch (Exception e) {
            System.err.println("❌ Ошибка при отправке видео: " + e.getMessage());
            e.printStackTrace();
        }
    }


    public void sendPhoto(long chatId, String fileId, String caption) {

        if (!checkPostFileId(fileId)) {
            return;
        }

        String url = "https://api.telegram.org/bot" + botConfigService.getBotToken() + "/sendPhoto";

        Map<String, Object> json = new HashMap<>();
        json.put("chat_id", chatId);
        json.put("photo", fileId);  // Передаём file_id
        json.put("caption", caption != null ? caption : ""); // Подпись (если есть)

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        HttpEntity<Map<String, Object>> request = new HttpEntity<>(json, headers);

        try {
            restTemplate.postForEntity(url, request, String.class);
            System.out.println("✅ Фото успешно отправлено.");
        } catch (Exception e) {
            System.err.println("❌ Ошибка при отправке фото: " + e.getMessage());
            e.printStackTrace();
        }
    }
}
