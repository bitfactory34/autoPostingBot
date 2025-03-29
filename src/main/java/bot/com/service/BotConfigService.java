package bot.com.service;

import bot.com.model.BotSettings;
import bot.com.repository.BotSettingsRepository;
import lombok.Getter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.io.*;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

@Service
public class BotConfigService {

    private final BotSettingsRepository repository;

    @Getter
    @Value("${telegram.bot.adminChatId}")
    private long adminChatId;

    @Getter
    @Value("${telegram.bot.chatId}")
    private long chatId;// ID чата для отправки постов

    @Getter
    @Value("${telegram.bot.token}")
    private String botToken;

    public BotConfigService(BotSettingsRepository botSettingsRepository) {
        this.repository = botSettingsRepository;
    }

    public BotSettings getSettings() {
        return repository.findById(1L).orElseGet(() -> {
            BotSettings settings = new BotSettings();
            settings.setLastPostTime(System.currentTimeMillis());
            settings.setPostInterval(6000L);
            return repository.save(settings);
        });
    }

    public void updateLastPostTime(long time) {
        BotSettings settings = getSettings();
        settings.setLastPostTime(time);
        repository.save(settings);
    }

    public void updatePostInterval(long minutes) {
        BotSettings settings = getSettings();
        settings.setPostInterval(minutes);
        repository.save(settings);
    }

    public long getInterval() {
        return getSettings().getPostInterval();
    }

    public long getLastPostTime() {
        return getSettings().getLastPostTime();
    }

    @Configuration
    public class AppConfig {
        @Bean
        public RestTemplate restTemplate() {
            return new RestTemplate();
        }
    }
}
