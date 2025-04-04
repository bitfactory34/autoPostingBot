package bot.com.service;

import bot.com.controller.MessageController;
import bot.com.model.Photo;
import bot.com.model.TelegramUpdate;
import bot.com.model.Video;
import bot.com.session.*;
import bot.com.model.Post;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
public class AdminService {

    private final MessageController messageController;
    private final PostService postService;
    private final PostScheduler postScheduler;
    private final PostSessionManager sessionManager;
    private final EditSessionManager editSessionManager;
    private final PostViewSessionManager postViewSessionManager;

    public AdminService(MessageController messageController, PostService postService, PostScheduler postScheduler, PostSessionManager sessionManager, EditSessionManager editSessionManager, PostViewSessionManager postViewSessionManager) {
        this.messageController = messageController;
        this.postService = postService;
        this.postScheduler = postScheduler;
        this.sessionManager = sessionManager;
        this.editSessionManager = editSessionManager;
        this.postViewSessionManager = postViewSessionManager;
    }

    public void startEditingPost(long postId, long chatId) {
        Post post = postService.getPost(postId);
        if (post == null) {
            messageController.sendMessage(chatId, "❌ Пост не найден.");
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
        messageController.sendKeyboard(chatId, text, keyboard);
    }

    public void finishEditing(long chatId) {
        EditPostSession session = editSessionManager.getSession(chatId);
        List<String> photoIds = new ArrayList<>();
        List<String> videoIds = new ArrayList<>();
        messageController.sendMessage(chatId, "\uD83D\uDCDD Ваш измененный пост: ");

        for (Map.Entry<Long, String> entry : session.getNewPhotos().entrySet()) {
            photoIds.add(entry.getValue());
        }
        for (Map.Entry<Long, String> entry : session.getNewVideos().entrySet()) {
            videoIds.add(entry.getValue());
        }
        messageController.sendMessage(chatId, photoIds, videoIds, session.getNewText());

        List<String> keyboard = List.of("✅ Сохранить", "\uD83D\uDCBE Продолжить редактирование");
        messageController.sendKeyboard(chatId, "\uD83C\uDFAF Выберете действие: ", keyboard);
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
        messageController.removeReplyKeyboard(chatId, "✅ Пост успешно сохранен");
    }

    public void deleteMedia(long chatId, long mediaId) {
        EditPostSession session = editSessionManager.getSession(chatId);
        if (session.getNewPhotos().containsKey(mediaId)) {
            session.getNewPhotos().remove(mediaId);
            messageController.sendMessage(chatId, "\uD83D\uDDD1 Фото удалено");
        } else if (session.getNewVideos().containsKey(mediaId)) {
            session.getNewVideos().remove(mediaId);
            messageController.sendMessage(chatId, "\uD83D\uDDD1 Видео удалено");
        } else {
            messageController.sendMessage(chatId, "⚠\uFE0F Что то пошло не так");
        }
    }

    public void editMedia(long chatId, long mediaId) {
        messageController.sendMessage(chatId, "\uD83D\uDD01 Отправьте другое фото или видео");
        messageController.waitForMessage(chatId, message -> {
            EditPostSession session = editSessionManager.getSession(chatId);
            if (session.getNewPhotos().containsKey(mediaId)) {
                session.getNewPhotos().put(mediaId, message.getPhoto().getFirst().getFile_id());
                messageController.sendMessage(chatId, "\uD83D\uDCF7 Фото обновлено");
            } else if (session.getNewVideos().containsKey(mediaId)) {
                session.getNewVideos().put(mediaId, message.getVideo().getFile_id());
                messageController.sendMessage(chatId, "\uD83C\uDFA5 Видео обновлено");
            } else {
                messageController.sendMessage(chatId, "⚠\uFE0F Что то пошло не так");
            }
        });
    }

    public void editPostText(long chatId) {
        messageController.sendMessage(chatId, "✍️ Введите новый текст для поста:");
        messageController.waitForMessage(chatId, message -> {
            EditPostSession session = editSessionManager.getSession(chatId);
            String text = message.getText();
            if (text != null && !text.isEmpty()) {
                session.setNewText(text);
                messageController.sendMessage(chatId, "✅ Новый текст добавлен.");
            } else {
                messageController.sendMessage(chatId, "❌ Вы отправили пустой текст.");
            }
        });
    }

    public void addMediaToPost(long chatId) {
        EditPostSession session = editSessionManager.getSession(chatId);
        if (session == null) {
            messageController.sendMessage(chatId, "\uD83D\uDEAB Сессия еще не началась");
            return;
        }
        session.setWaitingForMedia(true);
        messageController.sendMessage(chatId, "\uD83D\uDCE4 Отправьте фото или видео");
        messageController.waitForMessage(chatId, message -> {
            System.out.println("Бот получил сообщение");
            Post post = postService.getPost(session.getPostId());

            if (message.getVideo() != null) {
                System.out.println("бот получил видео");
                session.getNewVideos().put(postService.saveVideo(message.getVideo().getFile_id(), post), message.getVideo().getFile_id());
                messageController.sendMessage(chatId, "\uD83C\uDFA5 Видео добавлено");
            }
            if (message.getPhoto() != null) {
                System.out.println("бот получил фото");
                session.getNewPhotos().put(postService.savePhoto(message.getPhoto().getFirst().getFile_id(), post), message.getPhoto().getFirst().getFile_id());
                messageController.sendMessage(chatId, "\uD83D\uDCF7 Фото добавлено");
            }
        });
    }

    public void showPostMedia(long chatId) {
        EditPostSession session = editSessionManager.getSession(chatId);
        if (session == null) {
            messageController.sendMessage(chatId, "❌ Сессия редактирования еще не открыта, начните заново");
            return;
        }
        Post post = postService.getPost(session.getPostId());
        if (post == null) {
            messageController.sendMessage(chatId, "❌ Пост не найден.");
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
            messageController.sendMessage(chatId, "\uD83D\uDEAB В этом посте нет видео или фото");
        }

        String text = "\uD83C\uDFAF Выберете действие: ";

        for (long photoId : photoIds) {
            List<List<Map<String, Object>>> keyboard = List.of(
                    List.of(
                            messageController.button("✏\uFE0F Редактировать", "EDIT_FILE:" + photoId)
                    ),
                    List.of(
                            messageController.button("❌ Удалить", "DELETE_FILE:" + photoId)
                    )
            );

            messageController.sendMessage(chatId, List.of(session.getNewPhotos().get(photoId)), new ArrayList<>(), "");
            messageController.sendMessageWithKeyboard(chatId, text, keyboard);
        }

        for (long videoId : videoIds) {
            List<List<Map<String, Object>>> keyboard = List.of(
                    List.of(
                            messageController.button("✏\uFE0F Редактировать", "EDIT_FILE:" + videoId)
                    ),
                    List.of(
                            messageController.button("❌ Удалить", "DELETE_FILE:" + videoId)
                    )
            );
            messageController.sendMessage(chatId, List.of(session.getNewVideos().get(videoId)), new ArrayList<>(), "");
            messageController.sendMessageWithKeyboard(chatId, text, keyboard);
        }
    }

    public void publishNow(long postId, long adminId) {
        Post post = postService.getPost(postId);
        if (post == null) {
            messageController.sendMessage(adminId, "⚠\uFE0FПост не найден.");
            return;
        }
        postScheduler.publishPost(post);
        messageController.sendMessage(adminId, "📤 Пост опубликован (ID: " + post.getId() + ")");
    }

    public void deletePost(long postId, long chatId) {
        messageController.sendKeyboard(chatId, "❗Вы уверены, что хотите удалить пост (ID: " + postId + ") ?", List.of("✅Да, удалить", "❌Нет, отменить"));
        messageController.waitForMessage(chatId, message -> {
            if (message.getText().startsWith("✅Да, удалить")) {
                postService.deletePost(postId);
                messageController.removeReplyKeyboard(chatId, "\uD83D\uDDD1Пост удален (ID: " + postId + ").");
            } else {
                messageController.removeReplyKeyboard(chatId, "❌Пост не будет удален (ID: " + postId + ").");
            }
        });
    }

    public void startPostCreation(long chatId) {
        sessionManager.startSession(chatId);
        messageController.sendMessage(chatId, "💬 Введите текст для нового поста:");
        messageController.waitForMessage(chatId, message -> {
            PostCreationSession session = sessionManager.getSession(chatId);
            if (session != null) {
                session.setText(message.getText());
                session.setWaitingForMedia(true);
                messageController.sendMessage(chatId, "\uD83D\uDCE4Теперь отправьте фото и видео. Когда закончите — напишите /done.");
            }
        });
    }

    public void handleMediaMessage(TelegramUpdate update) {
        long chatId = update.getMessage().getChat().getId();
        if (!sessionManager.hasSession(chatId)) return;

        if (update.getMessage().getText() != null && !update.getMessage().getText().startsWith("/done")) {
            messageController.sendMessage(chatId, "❗\uFE0F Это не фото и не видео");
            return;
        }

        PostCreationSession session = sessionManager.getSession(chatId);
        TelegramUpdate.Message message = update.getMessage();

        if (message.getPhoto() != null) {
            session.addPhoto(message.getPhoto().getFirst().getFile_id());
            messageController.sendMessage(chatId, "✅ Фото добавлено");
        }

        if (message.getVideo() != null) {
            session.addVideo(message.getVideo().getFile_id());
            messageController.sendMessage(chatId, "✅ Видео добавлено");
        }
    }

    public void handleDoneCommandWithCreation(long chatId) {
        PostCreationSession session = sessionManager.getSession(chatId);
        if (session == null || session.getText() == null) {
            messageController.sendMessage(chatId, "⚠\uFE0F Нет активной сессии или вы не ввели текст.");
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
        messageController.sendMessage(chatId, "\uD83C\uDF89 Пост успешно сохранён!");
    }


    //готов полностью
    public void showPosts(long chatId, int postId) {
        PostViewSession session = postViewSessionManager.getOrCreateSession(chatId);

// Удаляем старые сообщения
        Optional.ofNullable(session.getMessageIdPost())
                .ifPresent(ids -> ids.forEach(id -> messageController.deleteMessage(chatId, id)));

        Optional.ofNullable(session.getMessageIdKeyboard())
                .ifPresent(id -> messageController.deleteMessage(chatId, id));

// Загружаем пост
        Post post = session.getPosts().get(postId);
        List<String> photos = post.getPhotos().stream().map(Photo::getFileId).toList();
        List<String> videos = post.getVideos().stream().map(Video::getFileId).toList();
        session.setMessageIdPost(messageController.sendMediaGroupAndGetIds(chatId, photos, videos, ""));

// Клавиатура
        List<List<Map<String, Object>>> keyboard = new ArrayList<>();

// Строка с "Предыдущий" и "Следующий"
        List<Map<String, Object>> navButtons = new ArrayList<>();
        if (postId > 0) navButtons.add(messageController.button("◀ Предыдущий", "SHOW_POST" + (postId - 1)));
        if (postId < session.getPosts().size() - 1) navButtons.add(messageController.button("Следующий ▶", "SHOW_POST" + (postId + 1)));
        if (!navButtons.isEmpty()) keyboard.add(navButtons);

// Всегда добавляем эти действия
        keyboard.add(List.of(
                messageController.button("✅ Опубликовать", "PUBLISH_POST" + postId),
                messageController.button("✏️ Изменить", "EDIT_POST" + postId)
        ));
        keyboard.add(List.of(
                messageController.button("\uD83D\uDDD1 Удалить", "MAIN_MENU"),
                messageController.button("↩ Вернуться", "MAIN_MENU")
        ));

// Отправляем клавиатуру
        long messageId = messageController.sendMessageWithKeyboard(chatId, "Выберите действие для поста:", keyboard);
        session.setMessageIdKeyboard(messageId);

    }
}
