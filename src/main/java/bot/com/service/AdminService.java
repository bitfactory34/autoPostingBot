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
    private final PostSessionManager sessionManager;

    public AdminService(MessageService messageService, PostService postService, PostSessionManager sessionManager) {
        this.messageService = messageService;
        this.postService = postService;
        this.sessionManager = sessionManager;
    }

    public void startPostCreation(long chatId) {
        sessionManager.startSession(chatId);
        messageService.sendMessage(chatId, "Введите текст для нового поста:");
        messageService.waitForMessage(chatId, message -> {
            PostCreationSession session = sessionManager.getSession(chatId);
            if (session != null) {
                session.setText(message.getText());
                messageService.sendMessage(chatId, "Теперь отправьте фото и видео (минимум 2 каждого типа). Когда закончите — напишите /done.");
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

    public void handleDoneCommand(long chatId) {
        PostCreationSession session = sessionManager.getSession(chatId);
        if (session == null || session.getText() == null) {
            messageService.sendMessage(chatId, "Нет активной сессии или вы не ввели текст.");
            return;
        }

        if (session.getPhotoFileIds().isEmpty() && session.getVideoFileIds().isEmpty()) {
            messageService.sendMessage(chatId, "Вы не отправили фото или видео");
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
        messageService.sendMessage(chatId, "Пост успешно сохранён!");
    }

    public void listAllPosts(long chatId) {
        List<Post> posts = postService.getAllPosts();

        for (Post post : posts) {
            List<String> photoIds = postService.getPhotosByPost(post).stream().map(Photo::getFileId).toList();
            List<String> videoIds = postService.getVideosByPost(post).stream().map(Video::getFileId).toList();

            List<List<Map<String, Object>>> keyboard = List.of(
                    List.of(
                            messageService.button("Удалить", "DELETE_POST:" + post.getId()),
                            messageService.button("Изменить", "EDIT_POST:" + post.getId()),
                            messageService.button("Опубликовать", "PUBLISH_NOW:" + post.getId())
                    )
            );

            // если нет медиа — просто текст + кнопки
            if (photoIds.isEmpty() && videoIds.isEmpty()) {
                messageService.sendMessageWithKeyboard(chatId, post.getText(), keyboard);
            } else {
                messageService.sendMediaGroup(chatId, photoIds, videoIds, post.getText());
                messageService.sendMessageWithKeyboard(chatId, "Выберете действие: ", keyboard);
            }
        }
    }

}
