package bot.com.service;

import bot.com.controller.MessageController;
import bot.com.session.GlobalSessionManager;
import bot.com.model.Post;
import bot.com.session.EditPostSession;
import bot.com.session.PostViewSession;
import bot.com.session.PostViewSessionManager;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
public class PostEditService {
    private final PostService postService;
    private final GlobalSessionManager globalManager;
    private final PostViewSessionManager viewSessionManager;
    private final MessageController messageController;

    public PostEditService(PostService postService, GlobalSessionManager globalManager, PostViewSessionManager viewSessionManager, MessageController messageController) {
        this.postService = postService;
        this.globalManager = globalManager;
        this.viewSessionManager = viewSessionManager;
        this.messageController = messageController;
    }


    public void startEditingPost(long postId, long chatId) {
        PostViewSession viewSession = viewSessionManager.getOrCreateSession(chatId);

        Post post = postService.getPost(viewSession.getPosts().get(viewSession.getCurrentIndex()));

        globalManager.startSession(new EditPostSession(chatId, postId));
        EditPostSession session = globalManager.getSession(chatId, EditPostSession.class).orElse(null);
        if (session == null) return;

        session.setNewText(post.getText());

        session.setMessageIdPost(viewSession.getMessageIdPost());
        session.setMessageIdKeyboard(viewSession.getMessageIdKeyboard());

        post.getPhotos().forEach(photo -> session.getPhotos().add(photo.getFileId()));
        post.getVideos().forEach(video -> session.getVideos().add(video.getFileId()));
//
//        post.getPhotos().forEach(photo -> session.getNewPhotos().put(photo.getId(), photo.getFileId()));
//        post.getVideos().forEach(video -> session.getNewVideos().put(video.getId(), video.getFileId()));
        messageController.editMessageTextAndKeyboard(chatId, viewSession.getMessageIdKeyboard(), "📝 Так сейчас выглядит ваш пост:", List.of(List.of(messageController.button("✏ Изменить текст", "EDIT_TEXT"), messageController.button("🖼 Изменить медиа", "SHOW_MEDIA_POST:" + 0)), List.of(messageController.button("Добавить медиа", "ADD_MEDIA"), messageController.button("Назад", "SHOW_POST:" + viewSession.getCurrentIndex()))));
    }

    public void savePostAfterEditing(long chatId) {
//        EditPostSession session = globalManager.getSession(chatId);
//        postService.deletePost(session.getPostId());
//        Post post = new Post();
//        post.setText(session.getNewText());
//        post = postService.savePost(post);

//        for (Map.Entry<Long, String> entry : session.getNewPhotos().entrySet()) {
//            postService.savePhoto(entry.getValue(), post);
//        }
//        for (Map.Entry<Long, String> entry : session.getNewVideos().entrySet()) {
//            postService.saveVideo(entry.getValue(), post);
//        }
        messageController.removeReplyKeyboard(chatId, "✅ Пост успешно сохранен");
    }

    public void deleteMedia(long chatId, int mediaId) {
        EditPostSession session = globalManager.getSession(chatId, EditPostSession.class).orElse(null);
        if (session == null) return;

        if (session.getPhotos().size() - 1 >= mediaId && !session.getPhotos().isEmpty()) {
            session.getPhotos().remove(mediaId);
            messageController.editMessageTextAndKeyboard(chatId, session.getMessageIdKeyboard(), "Фото удалено", List.of(List.of(messageController.button("Назад", "CONTINUE_EDITING"))));
        } else if (session.getVideos().size() - 1 >= mediaId - session.getPhotos().size() && !session.getVideos().isEmpty()) {
            session.getVideos().remove(mediaId - session.getPhotos().size());
            messageController.editMessageTextAndKeyboard(chatId, session.getMessageIdKeyboard(), "Видео удалено", List.of(List.of(messageController.button("Назад", "CONTINUE_EDITING"))));
        }
    }

    public void editMedia(long chatId, int mediaId) {
        EditPostSession session = globalManager.getSession(chatId, EditPostSession.class).orElse(null);
        if (session == null) return;
        messageController.editMessageText(chatId,session.getMessageIdKeyboard() ,"\uD83D\uDD01 Отправьте другое фото или видео");

        if (session.getPhotos().size() - 1 >= mediaId && !session.getPhotos().isEmpty()) {
            session.getPhotos().remove(mediaId);
        } else if (session.getVideos().size() - 1 >= mediaId - session.getPhotos().size() && !session.getVideos().isEmpty()) {
            session.getVideos().remove(mediaId - session.getPhotos().size());
        }

        messageController.waitForMessage(chatId, message -> {
            if (message.getVideo() != null) {
                session.getVideos().add(message.getVideo().getFile_id());
                messageController.editMessageTextAndKeyboard(chatId, session.getMessageIdKeyboard(), "\uD83C\uDFA5 Видео обновлено", List.of(List.of(messageController.button("Назад", "CONTINUE_EDITING"))));
            }
            if (message.getPhoto() != null) {
                session.getPhotos().add(message.getPhoto().getFirst().getFile_id());
                messageController.editMessageTextAndKeyboard(chatId, session.getMessageIdKeyboard(), "\uD83C\uDFA5 Фото обновлено", List.of(List.of(messageController.button("Назад", "CONTINUE_EDITING"))));
            }
            messageController.deleteMessage(chatId, message.getMessage_id());
        });
    }

    public void editPostText(long chatId) {
        EditPostSession session = globalManager.getSession(chatId, EditPostSession.class).orElse(null);
        if (session == null) return;
        messageController.editMessageText(chatId, session.getMessageIdKeyboard(), "✍️ Введите новый текст для поста:");
        messageController.waitForMessage(chatId, message -> {
            String text = message.getText();
            if (text != null && !text.isEmpty()) {
                session.setNewText(text);
                messageController.deleteMessage(chatId, message.getMessage_id());
                showMainMenuEditing(chatId);
            }
        });
    }

    public void addMediaToPost(long chatId) {
        EditPostSession session = globalManager.getSession(chatId, EditPostSession.class).orElse(null);
        if (session == null) return;
        messageController.editMessageText(chatId, session.getMessageIdKeyboard(), "\uD83D\uDCE4 Отправьте фото или видео, только одно!");
        messageController.waitForMessage(chatId, message -> {
            if (message.getVideo() != null) {
                session.getVideos().add(message.getVideo().getFile_id());
                messageController.editMessageTextAndKeyboard(chatId, session.getMessageIdKeyboard(), "\uD83C\uDFA5 Видео добавлено", List.of(List.of(messageController.button("Добавить еще", "ADD_MEDIA")), List.of(messageController.button("Назад", "CONTINUE_EDITING"))));
            }
            if (message.getPhoto() != null) {
                session.getPhotos().add(message.getPhoto().getFirst().getFile_id());
                messageController.editMessageTextAndKeyboard(chatId, session.getMessageIdKeyboard(), "\uD83C\uDFA5 Фото добавлено", List.of(List.of(messageController.button("Добавить еще", "ADD_MEDIA")), List.of(messageController.button("Назад", "CONTINUE_EDITING"))));
            }
            messageController.deleteMessage(chatId, message.getMessage_id());
        });
    }

    public void showPostMedia(long chatId, int mediaId) {
        EditPostSession session = globalManager.getSession(chatId, EditPostSession.class).orElse(null);
        if (session == null) return;
        if (session.getPhotos().isEmpty() && session.getVideos().isEmpty()) {
            messageController.editMessageTextAndKeyboard(chatId, session.getMessageIdKeyboard(), "В этом посте нету медиа", List.of(List.of(messageController.button("Назад", "CONTINUE_EDITING"))));
            return;
        }

        Optional.ofNullable(session.getMessageIdPost()).ifPresent(ids -> ids.forEach(id -> messageController.deleteMessage(chatId, id)));
        Optional.of(session.getMessageIdKeyboard()).ifPresent(id -> messageController.deleteMessage(chatId, id));

        if (session.getPhotos().size() - 1 >= mediaId && !session.getPhotos().isEmpty()) {
            System.out.println("метод пытаеться показать фото с айди:" + mediaId);
            session.setMessageIdPost(messageController.sendMessage(chatId, List.of(session.getPhotos().get(mediaId)), List.of(), ""));
        } else if (session.getVideos().size() - 1 >= mediaId - session.getPhotos().size() && !session.getVideos().isEmpty()) {
            System.out.println("метод пытаеться показать видео с айди:" + mediaId);
            session.setMessageIdPost(messageController.sendMessage(chatId, List.of(), List.of(session.getVideos().get(mediaId - session.getPhotos().size())), ""));
        }

        List<List<Map<String, Object>>> keyboard = new ArrayList<>();

// Строка с "Предыдущий" и "Следующий"
        List<Map<String, Object>> navButtons = new ArrayList<>();
        if (mediaId > 0) navButtons.add(messageController.button("◀ Предыдущий", "SHOW_MEDIA_POST:" + (mediaId - 1)));
        if (mediaId < session.getVideos().size() - 1 + session.getPhotos().size())
            navButtons.add(messageController.button("Следующий ▶", "SHOW_MEDIA_POST:" + (mediaId + 1)));
        if (!navButtons.isEmpty()) keyboard.add(navButtons);

// Всегда добавляем эти действия
        keyboard.add(List.of(messageController.button("Изменить", "EDIT_POST_MEDIA:" + mediaId), messageController.button("Удалить", "DELETE_POST_MEDIA:" + mediaId)));
        keyboard.add(List.of(messageController.button("Назад", "CONTINUE_EDITING")));
// Отправляем клавиатуру
        session.setMessageIdKeyboard(messageController.sendMessageWithKeyboard(chatId, "Выберите действие для поста:", keyboard));
    }

//    public void finishEditing(long chatId) {
//        EditPostSession session = globalManager.getSession(chatId);
//        List<String> photoIds = new ArrayList<>();
//        List<String> videoIds = new ArrayList<>();
//        messageController.sendMessage(chatId, "\uD83D\uDCDD Ваш измененный пост: ");
////
////        for (Map.Entry<Long, String> entry : session.getNewPhotos().entrySet()) {
////            photoIds.add(entry.getValue());
////        }
////        for (Map.Entry<Long, String> entry : session.getNewVideos().entrySet()) {
////            videoIds.add(entry.getValue());
////        }
//        messageController.sendMessage(chatId, photoIds, videoIds, session.getNewText());
//
//        List<String> keyboard = List.of("✅ Сохранить", "\uD83D\uDCBE Продолжить редактирование");
//        messageController.sendKeyboard(chatId, "\uD83C\uDFAF Выберете действие: ", keyboard);
//    }

    public void showMainMenuEditing(long chatId) {
        EditPostSession session = globalManager.getSession(chatId, EditPostSession.class).orElse(null);
        if (session == null) return;
        PostViewSession viewSession = viewSessionManager.getOrCreateSession(chatId);

        Optional.ofNullable(session.getMessageIdPost()).ifPresent(ids -> ids.forEach(id -> messageController.deleteMessage(chatId, id)));
        Optional.of(session.getMessageIdKeyboard()).ifPresent(id -> messageController.deleteMessage(chatId, id));

        session.setMessageIdPost(messageController.sendMessage(chatId, session.getPhotos(), session.getVideos(), session.getNewText()));

        // Отправляем клавиатуру под сообщением
        List<List<Map<String, Object>>> keyboard = List.of(List.of(messageController.button("✏ Изменить текст", "EDIT_TEXT"), messageController.button("🖼 Изменить медиа", "SHOW_MEDIA_POST:" + 0)), List.of(messageController.button("Добавить медиа", "ADD_MEDIA"), messageController.button("Назад", "SHOW_POST:" + viewSession.getCurrentIndex())));
        session.setMessageIdKeyboard(messageController.sendMessageWithKeyboard(chatId, "📝 Так сейчас выглядит ваш пост:", keyboard));
    }
}
