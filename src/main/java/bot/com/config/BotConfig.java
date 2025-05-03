package bot.com.config;

import lombok.Getter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;

@Configuration
@Getter
public class BotConfig {

    @Value("${telegram.bot.token}")
    private String botToken;

    @Value("${telegram.webhook.url}")
    private String webhookUrl;

    @Value("${telegram.bot.chatId}")
    private long chatId;
}