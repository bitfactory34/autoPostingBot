package bot.com.service;

import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import com.google.gson.JsonObject;

import bot.com.config.BotConfig;
import bot.com.model.UserMessage;
import bot.com.repository.UserMessageRepository;

import java.util.*;

@Service
public class AdminService {

    private final BotConfig botConfig;
    private final UserMessageRepository messageRepository;
    private final RestTemplate restTemplate = new RestTemplate();
    private static final long ADMIN_CHAT_ID = 1255230769; // Укажи свой Telegram ID

    public AdminService(BotConfig botConfig, UserMessageRepository messageRepository) {
        this.botConfig = botConfig;
        this.messageRepository = messageRepository;
    }

    public void processAdminCommand(long chatId, String command, String text, String photoFileId, String videoFileId) {
        if (chatId != ADMIN_CHAT_ID) {
            sendMessage(chatId, "⛔ У вас нет прав на выполнение этой команды.");
            return;
        }

        if (command.equals("/addpost")) {
            addPost(chatId, text, photoFileId, videoFileId);
        } else if (command.startsWith("/editpost ")) {
            editPost(chatId, command.substring(10), text);
        } else if (command.startsWith("/editphoto ")) {
            editPhoto(chatId, command.substring(11), photoFileId);
        } else if (command.startsWith("/deletevideo ")) {
            deleteVideo(chatId, command.substring(13));
        } else if (command.startsWith("/editvideo ")) {
            editVideo(chatId, command.substring(11), videoFileId);
        } else if (command.startsWith("/showposts")) {
            listPosts(chatId);
        } else {
            sendMessage(chatId, "❌ Неизвестная команда.");
        }
    }

    private void addPost(long chatId, String text, String photoFileId, String videoFileId) {
        if (text == null || text.isEmpty()) {
            sendMessage(chatId, "❌ Нельзя добавить пустой пост.");
            return;
        }

        UserMessage post = new UserMessage();
        post.setChatId(chatId);
        post.setUsername("Admin");
        post.setText(text);
        post.setPhotoFileId(photoFileId);
        post.setVideoFileId(videoFileId);

        messageRepository.save(post);

        sendMessage(chatId, "✅ Пост успешно добавлен!");
    }

    private void listPosts(long chatId) {
        List<UserMessage> posts = messageRepository.findAll();
        if (posts.isEmpty()) {
            sendMessage(chatId, "📭 В базе данных нет постов.");
            return;
        }

        StringBuilder response = new StringBuilder("📋 Список постов:\n");
        for (UserMessage post : posts) {
            response.append("🔹 ID: ").append(post.getId())
                    .append("\n📄 Текст: ").append(post.getText());

            if (post.getPhotoFileId() != null) {
                response.append("\n🖼 Есть фото");
            }else {
                response.append("\n🖼 Нету фото");
            }
            if (post.getVideoFileId() != null) {
                response.append("\n🎥 Есть видео");
            }
            else {
                response.append("\n🎥 Нету видео");
            }
            response.append("\n\n");
        }

        sendMessage(chatId, response.toString());
    }

    private void editPost(long chatId, String postIdStr, String newText) {
        try {
            Long postId = Long.parseLong(postIdStr);
            Optional<UserMessage> optionalPost = messageRepository.findById(postId);

            if (optionalPost.isPresent()) {
                UserMessage post = optionalPost.get();
                post.setText(newText);
                messageRepository.save(post);
                sendMessage(chatId, "✅ Текст поста изменён!");
            } else {
                sendMessage(chatId, "❌ Пост с таким ID не найден.");
            }
        } catch (NumberFormatException e) {
            sendMessage(chatId, "❌ Неверный формат ID.");
        }
    }

    private void editVideo(long chatId, String postIdStr, String newVideoFileId) {
        try {
            Long postId = Long.parseLong(postIdStr);
            Optional<UserMessage> optionalPost = messageRepository.findById(postId);

            if (optionalPost.isPresent()) {
                UserMessage post = optionalPost.get();
                post.setVideoFileId(newVideoFileId);
                messageRepository.save(post);
                sendMessage(chatId, "✅ Видео поста изменено!");
            } else {
                sendMessage(chatId, "❌ Пост с таким ID не найден.");
            }
        } catch (NumberFormatException e) {
            sendMessage(chatId, "❌ Неверный формат ID.");
        }
    }

    private void deleteVideo(long chatId, String postIdStr) {
        try {
            Long postId = Long.parseLong(postIdStr);
            Optional<UserMessage> optionalPost = messageRepository.findById(postId);

            if (optionalPost.isPresent()) {
                UserMessage post = optionalPost.get();
                if (post.getVideoFileId() != null) {
                    post.setVideoFileId(null);
                    messageRepository.save(post);
                    sendMessage(chatId, "✅ Видео из поста удалено.");
                } else {
                    sendMessage(chatId, "⚠ В этом посте нет видео.");
                }
            } else {
                sendMessage(chatId, "❌ Пост с таким ID не найден.");
            }
        } catch (NumberFormatException e) {
            sendMessage(chatId, "❌ Неверный формат ID.");
        }
    }

    private void editPhoto(long chatId, String postIdStr, String newPhotoFileId) {
        try {
            Long postId = Long.parseLong(postIdStr);
            Optional<UserMessage> optionalPost = messageRepository.findById(postId);

            if (optionalPost.isPresent()) {
                UserMessage post = optionalPost.get();
                post.setPhotoFileId(newPhotoFileId);
                messageRepository.save(post);
                sendMessage(chatId, "Фото поста изменено!");
            } else {
                sendMessage(chatId, "Пост с таким ID не найден.");
            }
        } catch (NumberFormatException e) {
            sendMessage(chatId, "Неверный формат ID.");
        }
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
            String url = "https://api.telegram.org/bot" + botConfig.getBotToken() + "/sendMessage";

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

}