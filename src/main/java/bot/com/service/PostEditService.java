package bot.com.service;

import bot.com.controller.MessageController;
import bot.com.session.GlobalSessionManager;
import bot.com.model.Post;
import bot.com.session.EditPostSession;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
public class PostEditService {
    private final PostService postService;
    private final GlobalSessionManager globalManager;
    private final MessageController messageController;

    public PostEditService(PostService postService, GlobalSessionManager globalManager, MessageController messageController) {
        this.postService = postService;
        this.globalManager = globalManager;
        this.messageController = messageController;
    }


    public void startEditingPost(int postId, long chatId) {
        globalManager.clearSession(chatId);

        Post post = postService.getAllPosts().get(postId);

        globalManager.startSession(new EditPostSession(chatId, postId));
        EditPostSession session = globalManager.getSession(chatId, EditPostSession.class).orElse(null);
        if (session == null) return;

        session.setNewText(post.getText());

        session.setPostId(post.getId());

        post.getPhotos().forEach(photo -> session.getPhotos().add(photo.getFileId()));
        post.getVideos().forEach(video -> session.getVideos().add(video.getFileId()));

        showMainMenuEditing(chatId);
    }

    public void savePostAfterEditing(long chatId) {
        EditPostSession session = globalManager.getSession(chatId, EditPostSession.class).orElse(null);
        if (session == null) return;

        System.out.println("Удаляем пост: " + session.getPostId());
        postService.delete(session.getPostId());

        Post post = new Post();
        post.setText(session.getNewText());
        post = postService.savePost(post);

        Optional.ofNullable(session.getMessageIdPost()).ifPresent(ids -> ids.forEach(id -> messageController.deleteMessage(chatId, id)));
        for (String photoId : session.getPhotos()) postService.savePhoto(photoId, post);

        for (String videoId : session.getVideos()) postService.saveVideo(videoId, post);


        messageController.editMessageTextAndKeyboard(chatId, session.getMessageIdKeyboard(), "Пост успешно изменен", List.of(List.of(messageController.button("Назад", "POSTS"))));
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
        messageController.editMessageText(chatId,session.getMessageIdKeyboard() ,"Отправьте другое фото или видео");

        if (session.getPhotos().size() - 1 >= mediaId && !session.getPhotos().isEmpty()) {
            session.getPhotos().remove(mediaId);
        } else if (session.getVideos().size() - 1 >= mediaId - session.getPhotos().size() && !session.getVideos().isEmpty()) {
            session.getVideos().remove(mediaId - session.getPhotos().size());
        }

        messageController.waitForMessage(chatId, message -> {
            if (message.getVideo() != null) {
                session.getVideos().add(message.getVideo().getFile_id());
                messageController.editMessageTextAndKeyboard(chatId, session.getMessageIdKeyboard(), "Видео обновлено", List.of(List.of(messageController.button("<<Назад", "CONTINUE_EDITING"))));
            }
            if (message.getPhoto() != null) {
                session.getPhotos().add(message.getPhoto().getFirst().getFile_id());
                messageController.editMessageTextAndKeyboard(chatId, session.getMessageIdKeyboard(), "Фото обновлено", List.of(List.of(messageController.button("<<Назад", "CONTINUE_EDITING"))));
            }
            messageController.deleteMessage(chatId, message.getMessage_id());
        });
    }

    public void editPostText(long chatId) {
        EditPostSession session = globalManager.getSession(chatId, EditPostSession.class).orElse(null);
        if (session == null) return;
        messageController.editMessageText(chatId, session.getMessageIdKeyboard(), "Введите новый текст для поста:");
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
        messageController.editMessageText(chatId, session.getMessageIdKeyboard(), "Отправьте фото или видео, только одно!");
        messageController.waitForMessage(chatId, message -> {
            if (message.getVideo() != null) {
                session.getVideos().add(message.getVideo().getFile_id());
                messageController.editMessageTextAndKeyboard(chatId, session.getMessageIdKeyboard(), "Видео добавлено", List.of(List.of(messageController.button("Добавить еще", "ADD_MEDIA")), List.of(messageController.button("<<Назад", "CONTINUE_EDITING"))));
            }
            if (message.getPhoto() != null) {
                session.getPhotos().add(message.getPhoto().getFirst().getFile_id());
                messageController.editMessageTextAndKeyboard(chatId, session.getMessageIdKeyboard(), "Фото добавлено", List.of(List.of(messageController.button("Добавить еще", "ADD_MEDIA")), List.of(messageController.button("<<Назад", "CONTINUE_EDITING"))));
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
        if (mediaId > 0) navButtons.add(messageController.button("< Предыдущий", "SHOW_MEDIA_POST:" + (mediaId - 1)));
        if (mediaId < session.getVideos().size() - 1 + session.getPhotos().size())
            navButtons.add(messageController.button("Следующий >", "SHOW_MEDIA_POST:" + (mediaId + 1)));
        if (!navButtons.isEmpty()) keyboard.add(navButtons);

// Всегда добавляем эти действия
        keyboard.add(List.of(messageController.button("Изменить", "EDIT_POST_MEDIA:" + mediaId), messageController.button("Удалить", "DELETE_POST_MEDIA:" + mediaId)));
        keyboard.add(List.of(messageController.button("Назад", "CONTINUE_EDITING")));
// Отправляем клавиатуру
        session.setMessageIdKeyboard(messageController.sendMessageWithKeyboard(chatId, "Выберите действие для поста:", keyboard));
    }

    public void showMainMenuEditing(long chatId) {
        EditPostSession session = globalManager.getSession(chatId, EditPostSession.class).orElse(null);
        if (session == null) return;

        Optional.ofNullable(session.getMessageIdPost()).ifPresent(ids -> ids.forEach(id -> messageController.deleteMessage(chatId, id)));
        Optional.of(session.getMessageIdKeyboard()).ifPresent(id -> messageController.deleteMessage(chatId, id));

        session.setMessageIdPost(messageController.sendMessage(chatId, session.getPhotos(), session.getVideos(), session.getNewText()));

        // Отправляем клавиатуру под сообщением
        List<List<Map<String, Object>>> keyboard = List.of(List.of(messageController.button("Изменить текст", "EDIT_TEXT"), messageController.button("Изменить медиа", "SHOW_MEDIA_POST:" + 0)), List.of(messageController.button("Добавить медиа", "ADD_MEDIA"), messageController.button("<<Назад", "POSTS")), List.of(messageController.button("Сохранить", "DONE_EDITING")));
        session.setMessageIdKeyboard(messageController.sendMessageWithKeyboard(chatId, "Так сейчас выглядит ваш пост:", keyboard));
    }
}
