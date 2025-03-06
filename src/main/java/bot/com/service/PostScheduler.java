package bot.com.service;


import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import com.google.gson.JsonObject;

import bot.com.model.UserMessage;
import bot.com.repository.UserMessageRepository;
import java.util.List;
import java.util.Random;

@Service
public class PostScheduler {

    private final BotConfigService botConfigService;
    private final UserMessageRepository messageRepository;
    private final RestTemplate restTemplate = new RestTemplate();
    private final Random random = new Random();
    private static final long CHAT_ID = 123456789L;

    public PostScheduler(BotConfigService botConfigService, UserMessageRepository messageRepository) {
        this.botConfigService = botConfigService;
        this.messageRepository = messageRepository;
    }

    @Scheduled(fixedRate = 60000)
    public void checkAndPost() {
        long lastPostTime = botConfigService.getLastPostTime();
        long postInterval = botConfigService.getPostInterval();
        long currentTime = System.currentTimeMillis();

        if (currentTime - lastPostTime >= postInterval) {
            sendScheduledPost();
        }
    }

    private void sendScheduledPost() {
        List<UserMessage> messages = messageRepository.findAll();
        if (messages.isEmpty()) {
            return;
        }

        UserMessage randomMessage = messages.get(random.nextInt(messages.size()));
        sendPost(CHAT_ID, randomMessage.getText(), randomMessage.getPhotoFileId());

        botConfigService.updateLastPostTime(System.currentTimeMillis());
    }

    private void sendPost(long chatId, String text, String photoFileId) {
        if (photoFileId != null) {
            sendPhoto(chatId, photoFileId, text);
        } else {
            sendMessage(chatId, text);
        }
    }

    private void sendMessage(long chatId, String text) {
        String url = "https://api.telegram.org/bot" + botConfigService.getBotToken() + "/sendMessage";

        JsonObject json = new JsonObject();
        json.addProperty("chat_id", chatId);
        json.addProperty("text", text);

        restTemplate.postForObject(url, json.toString(), String.class);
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
