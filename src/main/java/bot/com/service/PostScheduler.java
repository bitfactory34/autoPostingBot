package bot.com.service;

import bot.com.model.Admin;
import bot.com.model.Photo;
import bot.com.model.Post;
import bot.com.model.Video;
import bot.com.repository.AdminRepository;
import bot.com.repository.PostRepository;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.sql.Time;
import java.util.List;
import java.util.Optional;
import java.util.Timer;
import java.util.TimerTask;

@Service
public class PostScheduler {

    private final BotConfigService botConfigService;
    private final AdminRepository adminRepository;
    private final PostRepository postRepository;
    private final PostService postService;
    private final MessageService messageService;

    public PostScheduler(BotConfigService botSettingsService, AdminRepository adminRepository, PostRepository postRepository, PostService postService, MessageService messageService) {
        this.botConfigService = botSettingsService;
        this.adminRepository = adminRepository;
        this.postRepository = postRepository;
        this.postService = postService;
        this.messageService = messageService;
    }

    @Scheduled(fixedRate = 600000)
    public void checkPostSchedule() {
        long lastPostTime = botConfigService.getLastPostTime();
        long interval = botConfigService.getInterval();
        long now = System.currentTimeMillis();

        long nextPostTime = lastPostTime + interval;

        if (now >= nextPostTime) {
            Post post = postRepository.findFirstByOrderByIdAsc();
            if (post == null) {
                notifyAdmins("📭 Нет постов для публикации.");
                return;
            }
            publishPost(post);
            notifyAdmins("⏰ Пост успешно опубликован");
        }
    }

    private void notifyAdmins(String text) {
        List<Long> adminIds = adminRepository.findAll().stream()
                .map(Admin::getTelegramId)
                .toList();

        for (Long adminId : adminIds) {
            messageService.sendMessage(adminId, text);
        }
    }

    public void publishPost(Post post) {
        List<String> photoIds = postService.getPhotosByPost(post).stream().map(Photo::getFileId).toList();
        List<String> videoIds = postService.getVideosByPost(post).stream().map(Video::getFileId).toList();
        String text = post.getText();

        if (photoIds.isEmpty() && videoIds.isEmpty()) {
            messageService.sendMessage(botConfigService.getChatId(), text);
            postService.deletePost(post.getId());
            return;
        }
        messageService.sendMediaGroup(botConfigService.getChatId(), photoIds, videoIds, text);
        postService.deletePost(post.getId());
        System.out.println("📤 Пост опубликован (ID: " + post.getId() + ")");
    }
}
