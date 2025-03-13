package bot.com.service;

import lombok.Getter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.io.*;
import java.util.HashMap;
import java.util.Map;

@Service
public class BotConfigService {

    private static final String CONFIG_FILE = "src/main/java/bot/com/bot_config.txt";
    private final Map<String, String> configData = new HashMap<>();

    @Getter
    @Value("${telegram.bot.adminChatId}")
    private long adminChatId;

    @Getter
    @Value("${telegram.bot.chatId}")
    private long chatId;// ID чата для отправки постов

    @Getter
    @Value("${telegram.bot.token}")
    private String botToken;

    public BotConfigService() {
        loadConfig();
    }

    private void loadConfig() {
        try (BufferedReader reader = new BufferedReader(new FileReader(CONFIG_FILE))) {
            String line;
            while ((line = reader.readLine()) != null) {
                String[] parts = line.split("=", 2);
                if (parts.length == 2) {
                    configData.put(parts[0].trim(), parts[1].trim());
                }
            }
        } catch (IOException e) {
            System.err.println("⚠ Ошибка при загрузке конфигурации: " + e.getMessage());
        }
    }

    public long getLastPostTime() {
        return Long.parseLong(configData.getOrDefault("last_post_time", "0"));
    }

    public long getPostInterval() {
        return Long.parseLong(configData.getOrDefault("post_interval", "0"));
    }

    public void updateLastPostTime(long timestamp) {
        configData.put("last_post_time", String.valueOf(timestamp));
        saveConfig();
    }

    public void updatePostInterval(long interval) {
        configData.put("post_interval", String.valueOf(interval));
        saveConfig();
    }

    private void saveConfig() {
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(CONFIG_FILE))) {
            for (Map.Entry<String, String> entry : configData.entrySet()) {
                writer.write(entry.getKey() + "=" + entry.getValue());
                writer.newLine();
            }
        } catch (IOException e) {
            System.err.println("⚠ Ошибка при сохранении конфигурации: " + e.getMessage());
        }
    }

    @Configuration
    public class AppConfig {
        @Bean
        public RestTemplate restTemplate() {
            return new RestTemplate();
        }
    }
}
