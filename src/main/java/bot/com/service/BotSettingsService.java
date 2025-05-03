package bot.com.service;

import bot.com.model.BotSettings;
import bot.com.repository.BotSettingsRepository;
import org.springframework.stereotype.Service;

@Service
public class BotSettingsService {
    private final BotSettingsRepository repository;

    public BotSettingsService(BotSettingsRepository repository) {
        this.repository = repository;
    }

    public BotSettings getSettings() {
        return repository.findAll().getLast(); // или findTopByOrderByIdDesc()
    }

    public void updateLastPostTime(long time) {
        BotSettings settings = getSettings();
        settings.setLastPostTime(time);
        repository.save(settings);
    }

    public void updatePostInterval(long millis) {
        BotSettings settings = getSettings();
        settings.setPostInterval(millis);
        repository.save(settings);
    }

    public long getInterval() {
        return getSettings().getPostInterval();
    }

    public long getLastPostTime() {
        return getSettings().getLastPostTime();
    }
}
