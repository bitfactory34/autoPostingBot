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

    private BotSettings getSettings() {
        return repository.findTopByOrderByIdDesc().orElse(null);
    }

    public void updateLastPostTime(long time) {
        BotSettings settings = getSettings();
        settings.setLastPostTime(time);
        repository.save(settings);
    }

    public void updatePostInterval(int millis) {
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

    public void setPublishing(boolean publishing) {
        getSettings().setAutoPostingEnabled(publishing);
        repository.save(getSettings());
    }

    public boolean isPublishingEnabled() {
        return getSettings().isAutoPostingEnabled();
    }
}
