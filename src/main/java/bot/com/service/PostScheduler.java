package bot.com.service;


import bot.com.model.Photo;
import bot.com.model.Video;
import bot.com.repository.PostRepository;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import bot.com.model.Post;

import java.util.*;

@Service
public class PostScheduler {

    private final BotConfigService botConfigService;
    private final PostRepository messageRepository;
    private final PostService postService;
    private final MessageService messageService;

    public PostScheduler(BotConfigService botConfigService, PostRepository messageRepository, PostService postService, MessageService messageService) {
        this.botConfigService = botConfigService;
        this.messageRepository = messageRepository;
        this.postService = postService;
        this.messageService = messageService;
    }

    @Scheduled(fixedRate = 600000000)
    public void checkAndPost() {
        long lastPostTime = botConfigService.getLastPostTime();
        long postInterval = botConfigService.getPostInterval();
        long currentTime = System.currentTimeMillis();

        if (currentTime - lastPostTime >= postInterval) {
            scheduleNextPost();
        }
    }

    private void scheduleNextPost() {
        Optional<Post> optionalPost = messageRepository.findFirstByOrderByIdAsc(); // Берём самый старый пост
        if (optionalPost.isEmpty()) {
            messageService.sendMessage(botConfigService.getAdminChatId(), "📭 Нет доступных постов для публикации.");
            System.out.println("📭 Нет доступных постов для публикации.");
            return;
        }

        Post nextPost = optionalPost.get();
        notifyAdminBeforePost(nextPost);
    }

    private void notifyAdminBeforePost(Post post) {
        long adminChatId = botConfigService.getAdminChatId();
        String message = "⚠ Внимание! Пост (ID: " + post.getId() + ") сейчас опубликуется";

        messageService.sendMessage(adminChatId, message);
        publishPost(post);

    }

    public void publishPost(Post post) {
        System.out.println("бот зашел в метод отправки поста");
        List<String> photoIds = postService.getPhotosByPost(post).stream().map(Photo::getFileId).toList();
        List<String> videoIds = postService.getVideosByPost(post).stream().map(Video::getFileId).toList();
        String text = post.getText();

        messageService.sendMediaGroup(botConfigService.getChatId(), photoIds, videoIds, text);
        postService.deletePost(post.getId());
    }


}
