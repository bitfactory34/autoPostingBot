package bot.com.service;

import bot.com.model.Photo;
import bot.com.model.TelegramUpdate;
import bot.com.model.Video;
import bot.com.session.EditPostSession;
import bot.com.session.EditSessionManager;
import bot.com.session.PostSessionManager;
import bot.com.session.PostCreationSession;
import bot.com.model.Post;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
public class AdminService {

    private final MessageService messageService;
    private final PostService postService;
    private final PostScheduler postScheduler;
    private final PostSessionManager sessionManager;
    private final EditSessionManager editSessionManager;

    public AdminService(MessageService messageService, PostService postService, PostScheduler postScheduler, PostSessionManager sessionManager, EditSessionManager editSessionManager) {
        this.messageService = messageService;
        this.postService = postService;
        this.postScheduler = postScheduler;
        this.sessionManager = sessionManager;
        this.editSessionManager = editSessionManager;
    }

    public void startEditingPost(long postId, long chatId) {
        Post post = postService.getPost(postId);
        if (post == null) {
            messageService.sendMessage(chatId, "❌ Пост не найден.");
            return;
        }

        editSessionManager.startSession(chatId, postId);
        EditPostSession session = editSessionManager.getSession(chatId);
        session.setPostId(postId);
        session.setNewText(post.getText());

        postService.getPost(postId).getPhotos().forEach(photo -> {
            session.getNewPhotos().put(photo.getId(), photo.getFileId());
        });
        postService.getPost(postId).getVideos().forEach(video -> {
            session.getNewVideos().put(video.getId(), video.getFileId());
        });

        String text = "Вы редактируете пост (ID: " + postId + ").\n" +
                "Выберите действие ниже или нажмите ✅ Готово, когда закончите:";

        List<String> keyboard = List.of("✏ Изменить текст", "🖼 Изменить медиа", "✅ Готово", "\uD83D\uDCE4 Добавить медиа");
        messageService.sendKeyboard(chatId, text, keyboard);
    }

    public void finishEditing(long chatId) {
        EditPostSession session = editSessionManager.getSession(chatId);
        List<String> photoIds = new ArrayList<>();
        List<String> videoIds = new ArrayList<>();
        messageService.sendMessage(chatId, "\uD83D\uDCDD Ваш измененный пост: ");

        for (Map.Entry<Long, String> entry : session.getNewPhotos().entrySet()) {
            photoIds.add(entry.getValue());
        }
        for (Map.Entry<Long, String> entry : session.getNewVideos().entrySet()) {
            videoIds.add(entry.getValue());
        }
        messageService.sendMediaGroup(chatId, photoIds, videoIds, session.getNewText());

        List<String> keyboard = List.of("✅ Сохранить", "\uD83D\uDCBE Продолжить редактирование");
        messageService.sendKeyboard(chatId, "\uD83C\uDFAF Выберете действие: ", keyboard);
    }

    public void savePostAfterEditing(long chatId) {
        EditPostSession session = editSessionManager.getSession(chatId);
        postService.deletePost(session.getPostId());
        Post post = new Post();
        post.setText(session.getNewText());
        post = postService.savePost(post);

        for (Map.Entry<Long, String> entry : session.getNewPhotos().entrySet()) {
            postService.savePhoto(entry.getValue(), post);
        }
        for (Map.Entry<Long, String> entry : session.getNewVideos().entrySet()) {
            postService.saveVideo(entry.getValue(), post);
        }
        messageService.removeReplyKeyboard(chatId, "✅ Пост успешно сохранен");
    }

    public void deleteMedia(long chatId, long mediaId) {
        EditPostSession session = editSessionManager.getSession(chatId);
        if (session.getNewPhotos().containsKey(mediaId)) {
            session.getNewPhotos().remove(mediaId);
            messageService.sendMessage(chatId, "\uD83D\uDDD1 Фото удалено");
        } else if (session.getNewVideos().containsKey(mediaId)) {
            session.getNewVideos().remove(mediaId);
            messageService.sendMessage(chatId, "\uD83D\uDDD1 Видео удалено");
        } else {
            messageService.sendMessage(chatId, "⚠\uFE0F Что то пошло не так");
        }
    }

    public void editMedia(long chatId, long mediaId) {
        messageService.sendMessage(chatId, "\uD83D\uDD01 Отправьте другое фото или видео");
        messageService.waitForMessage(chatId, message -> {
            EditPostSession session = editSessionManager.getSession(chatId);
            if (session.getNewPhotos().containsKey(mediaId)) {
                session.getNewPhotos().put(mediaId, message.getPhoto().getFirst().getFile_id());
                messageService.sendMessage(chatId, "\uD83D\uDCF7 Фото обновлено");
            } else if (session.getNewVideos().containsKey(mediaId)) {
                session.getNewVideos().put(mediaId, message.getVideo().getFile_id());
                messageService.sendMessage(chatId, "\uD83C\uDFA5 Видео обновлено");
            } else {
                messageService.sendMessage(chatId, "⚠\uFE0F Что то пошло не так");
            }
        });
    }

    public void editPostText(long chatId) {
        messageService.sendMessage(chatId, "✍️ Введите новый текст для поста:");
        messageService.waitForMessage(chatId, message -> {
            EditPostSession session = editSessionManager.getSession(chatId);
            String text = message.getText();
            if (text != null && !text.isEmpty()) {
                session.setNewText(text);
                messageService.sendMessage(chatId, "✅ Новый текст добавлен.");
            } else {
                messageService.sendMessage(chatId, "❌ Вы отправили пустой текст.");
            }
        });
    }

    public void addMediaToPost(long chatId) {
        EditPostSession session = editSessionManager.getSession(chatId);
        if (session == null) {
            messageService.sendMessage(chatId, "\uD83D\uDEAB Сессия еще не началась");
            return;
        }
        session.setWaitingForMedia(true);
        messageService.sendMessage(chatId, "\uD83D\uDCE4 Отправьте фото или видео");
        messageService.waitForMessage(chatId, message -> {
            System.out.println("Бот получил сообщение");
            Post post = postService.getPost(session.getPostId());

            if (message.getVideo() != null) {
                System.out.println("бот получил видео");
                session.getNewVideos().put(postService.saveVideo(message.getVideo().getFile_id(), post), message.getVideo().getFile_id());
                messageService.sendMessage(chatId, "\uD83C\uDFA5 Видео добавлено");
            }
            if (message.getPhoto() != null) {
                System.out.println("бот получил фото");
                session.getNewPhotos().put(postService.savePhoto(message.getPhoto().getFirst().getFile_id(), post), message.getPhoto().getFirst().getFile_id());
                messageService.sendMessage(chatId, "\uD83D\uDCF7 Фото добавлено");
            }
        });
    }

    public void showPostMedia(long chatId) {
        EditPostSession session = editSessionManager.getSession(chatId);
        if (session == null) {
            messageService.sendMessage(chatId, "❌ Сессия редактирования еще не открыта, начните заново");
            return;
        }
        Post post = postService.getPost(session.getPostId());
        if (post == null) {
            messageService.sendMessage(chatId, "❌ Пост не найден.");
            return;
        }

        List<Long> photoIds = new ArrayList<>();
        List<Long> videoIds = new ArrayList<>();

        for (Map.Entry<Long, String> entry : session.getNewPhotos().entrySet()) {
            photoIds.add(entry.getKey());
        }
        for (Map.Entry<Long, String> entry : session.getNewVideos().entrySet()) {
            videoIds.add(entry.getKey());
        }

        if (photoIds.isEmpty() && videoIds.isEmpty()) {
            messageService.sendMessage(chatId, "\uD83D\uDEAB В этом посте нет видео или фото");
        }

        String text = "\uD83C\uDFAF Выберете действие: ";

        for (long photoId : photoIds) {
            List<List<Map<String, Object>>> keyboard = List.of(
                    List.of(
                            messageService.button("✏\uFE0F Редактировать", "EDIT_FILE:" + photoId)
                    ),
                    List.of(
                            messageService.button("❌ Удалить", "DELETE_FILE:" + photoId)
                    )
            );

            messageService.sendMediaGroup(chatId, List.of(session.getNewPhotos().get(photoId)), new ArrayList<>(), "");
            messageService.sendMessageWithKeyboard(chatId, text, keyboard);
        }

        for (long videoId : videoIds) {
            List<List<Map<String, Object>>> keyboard = List.of(
                    List.of(
                            messageService.button("✏\uFE0F Редактировать", "EDIT_FILE:" + videoId)
                    ),
                    List.of(
                            messageService.button("❌ Удалить", "DELETE_FILE:" + videoId)
                    )
            );
            messageService.sendMediaGroup(chatId, List.of(session.getNewVideos().get(videoId)), new ArrayList<>(), "");
            messageService.sendMessageWithKeyboard(chatId, text, keyboard);
        }
    }

    public void publishNow(long postId, long adminId) {
        Post post = postService.getPost(postId);
        if (post == null) {
            messageService.sendMessage(adminId, "⚠\uFE0FПост не найден.");
            return;
        }
        postScheduler.publishPost(post);
        messageService.sendMessage(adminId, "📤 Пост опубликован (ID: " + post.getId() + ")");
    }

    public void deletePost(long postId, long chatId) {
        messageService.sendKeyboard(chatId, "❗Вы уверены, что хотите удалить пост (ID: " + postId + ") ?", List.of("✅Да, удалить", "❌Нет, отменить"));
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
                session.setWaitingForMedia(true);
                messageService.sendMessage(chatId, "\uD83D\uDCE4Теперь отправьте фото и видео. Когда закончите — напишите /done.");
            }
        });
    }

    public void handleMediaMessage(TelegramUpdate update) {
        long chatId = update.getMessage().getChat().getId();
        if (!sessionManager.hasSession(chatId)) return;

        if (update.getMessage().getText() != null && !update.getMessage().getText().startsWith("/done")) {
            messageService.sendMessage(chatId, "❗\uFE0F Это не фото и не видео");
            return;
        }

        PostCreationSession session = sessionManager.getSession(chatId);
        TelegramUpdate.Message message = update.getMessage();

        if (message.getPhoto() != null) {
            session.addPhoto(message.getPhoto().getFirst().getFile_id());
            messageService.sendMessage(chatId, "✅ Фото добавлено");
        }

        if (message.getVideo() != null) {
            session.addVideo(message.getVideo().getFile_id());
            messageService.sendMessage(chatId, "✅ Видео добавлено");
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
        messageService.sendMessage(chatId, "\uD83C\uDF89 Пост успешно сохранён!");
    }

    public void listAllPosts(long chatId) {
        List<Post> posts = postService.getAllPosts();

        if (posts.isEmpty()) {
            messageService.sendMessage(chatId, "\uD83D\uDCED У вас нет постов. ");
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
