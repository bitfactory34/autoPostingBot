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

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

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

    public void processAdminCommand(long chatId, String command, String text, String photoFileId) {
        if (chatId != ADMIN_CHAT_ID) {
            sendMessage(chatId, "⛔ У вас нет прав на выполнение этой команды.");
            return;
        }

        if (command.equals("/addpost")) {
            addPost(chatId, text, photoFileId);
        } else if (command.startsWith("/editpost ")) {
            editPost(chatId, command.substring(10), text);
        } else if (command.startsWith("/editphoto ")) {
            editPhoto(chatId, command.substring(11), photoFileId);
        } else {
            sendMessage(chatId, "❌ Неизвестная команда.");
        }
    }

    private void addPost(long chatId, String text, String photoFileId) {
        if (text == null || text.isEmpty()) {
            sendMessage(chatId, "❌ Нельзя добавить пустой пост.");
            return;
        }

        UserMessage post = new UserMessage();
        post.setChatId(chatId);
        post.setUsername("Admin");
        post.setText(text);
        post.setPhotoFileId(photoFileId);
        messageRepository.save(post);

        sendMessage(chatId, "✅ Пост успешно добавлен!");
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