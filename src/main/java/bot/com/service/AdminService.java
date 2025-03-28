package bot.com.service;

import bot.com.model.Photo;
import bot.com.model.TelegramUpdate;
import bot.com.model.Video;
import bot.com.session.PostSessionManager;
import bot.com.session.PostCreationSession;
import bot.com.model.Post;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

@Service
public class AdminService {

    private final MessageService messageService;
    private final PostService postService;
    private final PostScheduler postScheduler;
    private final PostSessionManager sessionManager;

    public AdminService(MessageService messageService, PostService postService, PostScheduler postScheduler, PostSessionManager sessionManager) {
        this.messageService = messageService;
        this.postService = postService;
        this.postScheduler = postScheduler;
        this.sessionManager = sessionManager;
    }

    public void publishNow(long postId, long adminId) {
        Post post = postService.getPost(postId);
        if (post == null) {
            messageService.sendMessage(adminId, "⚠\uFE0FПост не найден.");
            return;
        }
        postScheduler.publishPost(post);
        messageService.sendMessage(adminId, "✅Пост отправлен");
    }

    public void deletePost(long postId, long chatId) {
        messageService.sendOneTimeKeyboard(chatId, "❗Вы уверены, что хотите удалить пост (ID: " + postId + ") ?", List.of("✅Да, удалить", "❌Нет, отменить"));
        messageService.waitForMessage(chatId, message -> {
            if (message.getText().startsWith("✅Да, удалить")) {
                postService.deletePost(postId);
                messageService.removeReplyKeyboard(chatId, "\uD83D\uDDD1Пост удален (ID: " + postId + ").");
            } else {
                messageService.removeReplyKeyboard(chatId, "❌Пост не будет удален (ID: " + postId + ").");
            }
        });
    }

    public void startPostCreation(long chatId) {
        sessionManager.startSession(chatId);
        messageService.sendMessage(chatId, "💬 Введите текст для нового поста:");
        messageService.waitForMessage(chatId, message -> {
            PostCreationSession session = sessionManager.getSession(chatId);
            if (session != null) {
                session.setText(message.getText());
                messageService.sendMessage(chatId, "\uD83D\uDCE4Теперь отправьте фото и видео. Когда закончите — напишите /done.");
            }
        });
    }

    public void handleMediaMessage(TelegramUpdate update) {
        long chatId = update.getMessage().getChat().getId();
        if (!sessionManager.hasSession(chatId)) return;

        PostCreationSession session = sessionManager.getSession(chatId);
        TelegramUpdate.Message message = update.getMessage();

        if (message.getPhoto() != null) {
            session.addPhoto(message.getPhoto().getFirst().getFile_id());
        }

        if (message.getVideo() != null) {
            session.addVideo(message.getVideo().getFile_id());
        }
    }

    public void handleDoneCommandWithCreation(long chatId) {
        PostCreationSession session = sessionManager.getSession(chatId);
        if (session == null || session.getText() == null) {
            messageService.sendMessage(chatId, "⚠\uFE0F Нет активной сессии или вы не ввели текст.");
            return;
        }

        // Сохраняем пост
        Post post = new Post();
        post.setText(session.getText());
        post = postService.savePost(post);

        for (String photoId : session.getPhotoFileIds()) {
            postService.savePhoto(photoId, post);
        }

        for (String videoId : session.getVideoFileIds()) {
            postService.saveVideo(videoId, post);
        }

        sessionManager.endSession(chatId);
        messageService.sendMessage(chatId, "✅ Пост успешно сохранён!");
    }

    public void listAllPosts(long chatId) {
        List<Post> posts = postService.getAllPosts();

        if (posts.isEmpty()) {
            messageService.sendMessage(chatId, "\uD83D\uDCED У вас нет постов");
        }

        for (Post post : posts) {
            List<String> photoIds = postService.getPhotosByPost(post).stream().map(Photo::getFileId).toList();
            List<String> videoIds = postService.getVideosByPost(post).stream().map(Video::getFileId).toList();

            List<List<Map<String, Object>>> keyboard = List.of(
                    List.of(
                            messageService.button("❌ Удалить пост", "DELETE_POST:" + post.getId()),
                            messageService.button("✏\uFE0F Редактировать", "EDIT_POST:" + post.getId())
                    ),
                    List.of(
                            messageService.button("\uD83D\uDE80 Опубликовать сейчас", "PUBLISH_NOW:" + post.getId())
                    )
            );

            // если нет медиа — просто текст + кнопки
            if (photoIds.isEmpty() && videoIds.isEmpty()) {
                messageService.sendMessageWithKeyboard(chatId, post.getText(), keyboard);
            } else {
                messageService.sendMediaGroup(chatId, photoIds, videoIds, post.getText());
                messageService.sendMessageWithKeyboard(chatId, "Выберете действие для поста (ID: " + post.getId() + ")", keyboard);
            }
        }
    }

}
