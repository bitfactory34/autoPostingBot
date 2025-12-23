package bot.com.service;

import bot.com.config.BotConfig;
import bot.com.controller.MessageController;
import bot.com.model.Admin;
import bot.com.model.Photo;
import bot.com.model.Post;
import bot.com.model.Video;
import bot.com.repository.AdminRepository;
import bot.com.repository.PostRepository;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class PostScheduler {

    private final AdminRepository adminRepository;
    private final PostRepository postRepository;
    private final PostService postService;
    private final MessageController messageController;
    private final BotSettingsService botSettingsService;
    private final BotConfig botConfig;
    private boolean isAdminsNotified = false;

    public PostScheduler(AdminRepository adminRepository, PostRepository postRepository, PostService postService, MessageController messageController, BotSettingsService botSettingsService, BotConfig botConfig) {
        this.adminRepository = adminRepository;
        this.postRepository = postRepository;
        this.postService = postService;
        this.messageController = messageController;
        this.botSettingsService = botSettingsService;
        this.botConfig = botConfig;
    }

    @Scheduled(fixedRate = 300_000)
    public void checkPostSchedule() {
        if (!botSettingsService.isPublishingEnabled()) {
            return;
        }
        long lastPostTime = botSettingsService.getLastPostTime();
        long interval = botSettingsService.getInterval() * 60_000;
        long now = System.currentTimeMillis();

        long nextPostTime = lastPostTime + interval;

        if (now >= nextPostTime) {
            Post post = postRepository.findFirstByOrderByIdAsc();
            if (post == null) {
                if (!isAdminsNotified) {
                    notifyAdmins("📭 Нет постов для публикации.");
                    isAdminsNotified = true;
                }
                return;
            }
            isAdminsNotified = false;
            publishPost(post);
            postRepository.delete(post);
            notifyAdmins("⏰ Пост успешно опубликован");
        }
    }

    private void notifyAdmins(String text) {
        List<Long> adminIds = adminRepository.findAll().stream()
                .map(Admin::getChatId)
                .toList();

        for (Long adminId : adminIds) {
            messageController.sendMessage(adminId, text);
        }
    }

    public void publishPost(Post post) {
        System.out.println("📤 Публикация поста с ID: " + post.getId());
        List<String> photoIds = postService.getPhotosByPost(post).stream().map(Photo::getFileId).toList();
        List<String> videoIds = postService.getVideosByPost(post).stream().map(Video::getFileId).toList();
        String text = post.getText();

        if (photoIds.isEmpty() && videoIds.isEmpty()) {
            messageController.sendMessage(botConfig.getChatId(), text);
            botSettingsService.updateLastPostTime(System.currentTimeMillis());
            return;
        }
        messageController.sendMessage(botConfig.getChatId(), photoIds, videoIds, text);
        botSettingsService.updateLastPostTime(System.currentTimeMillis());
    }
}
