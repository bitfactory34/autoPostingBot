package bot.com.service;

import bot.com.controller.MessageController;
import bot.com.model.Post;
import bot.com.model.TelegramUpdate;
import bot.com.session.GlobalSessionManager;
import bot.com.session.PostCreationSession;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class CreatePostService {
    private final MessageController messageController;
    private final GlobalSessionManager sessionManager;
    private final PostService postService;
    private final MessageIdStorageService messageIdStorageService;

    public CreatePostService(MessageController messageController, GlobalSessionManager sessionManager, PostService postService, MessageIdStorageService messageIdStorageService) {
        this.messageController = messageController;
        this.sessionManager = sessionManager;
        this.postService = postService;
        this.messageIdStorageService = messageIdStorageService;
    }

    public void start(long chatId) {
        sessionManager.startSession(new PostCreationSession(chatId));
        messageController.editMessageText(chatId,messageIdStorageService.getMessageId(chatId), "💬 Введите текст для нового поста:");
        messageController.waitForMessage(chatId, message -> {
            PostCreationSession session = sessionManager.getSession(chatId, PostCreationSession.class).orElse(null);
            if (session == null) return;
            session.setText(message.getText());

            messageController.deleteMessage(chatId, message.getMessage_id());
            session.setWaitingForMedia(true);
            updatePostStatus(chatId, session);
        });
    }

    public void media(TelegramUpdate.Message msg) {
        long chatId = msg.getChat().getId();
        messageController.deleteMessage(chatId, msg.getMessage_id());
        PostCreationSession session = sessionManager.getSession(chatId, PostCreationSession.class).orElse(null);
        if (session == null) return;

        if (msg.getPhoto() == null && msg.getVideo() == null) {
            messageController.editMessageText(chatId, messageIdStorageService.getMessageId(chatId), "❗️Это не фото и не видео");
            try {
                Thread.sleep(2000);
            } catch (InterruptedException e) {
                throw new RuntimeException(e);
            }
            updatePostStatus(chatId, session);
            return;
        }

        if (msg.getPhoto() != null) session.addPhoto(msg.getPhoto().getFirst().getFile_id());
        if (msg.getVideo() != null) session.addVideo(msg.getVideo().getFile_id());

        updatePostStatus(chatId, session);
    }


    public void endCreation(long chatId) {
        PostCreationSession session = sessionManager.getSession(chatId, PostCreationSession.class).orElse(null);
        if (session == null) return;

        // Сохраняем пост
        Post post = new Post();
        post.setText(session.getText());
        post = postService.savePost(post);

        for (String photoId : session.getPhotoFileIds()) postService.savePhoto(photoId, post);

        for (String videoId : session.getVideoFileIds()) postService.saveVideo(videoId, post);

        sessionManager.clearSession(chatId);
        messageController.editMessageTextAndKeyboard(chatId, messageIdStorageService.getMessageId(chatId),"\uD83C\uDF89 Пост успешно сохранён!", List.of(List.of(messageController.button("Назад", "POSTS"))));
    }

    public void parse(long chatId) {
        sessionManager.startSession(new PostCreationSession(chatId));
        messageController.editMessageText(chatId, messageIdStorageService.getMessageId(chatId), "\uD83D\uDCE9 Отправьте пост я его скопирую!");
        messageController.waitForMessage(chatId, msg -> {
            PostCreationSession session = sessionManager.getSession(chatId, PostCreationSession.class).orElse(null);
            if (session == null) return;
            System.out.println(msg.getText());
            session.setText(msg.getText());

            messageController.deleteMessage(chatId, msg.getMessage_id());
            if (msg.getPhoto() != null) session.addPhoto(msg.getPhoto().getFirst().getFile_id());
            if (msg.getVideo() != null) session.addVideo(msg.getVideo().getFile_id());
            session.setWaitingForMedia(true);
            updatePostStatus(chatId, session);
        });
    }

    private void updatePostStatus(long chatId, PostCreationSession session) {
        String text = "📝Текст: добавлен ✅\n" +
                "\uD83D\uDDBC️ Фото: " +
                (session.getPhotoFilesLength() != 0 ? "добавлено(" + session.getPhotoFilesLength() + ")✅" : "не добавлено ❌") + "\n" +
                "🎥 Видео: " +
                (session.getVideoFilesLength() != 0 ? "добавлено(" + session.getVideoFilesLength() + ")✅" : "не добавлено ❌");

        messageController.editMessageTextAndKeyboard(
                chatId,
                messageIdStorageService.getMessageId(chatId),
                text,
                List.of(
                        List.of(messageController.button("✅ Готово", "DONE_CREATION")),
                        List.of(messageController.button("❌ Отменить", "CANCEL_CREATION"))
        ));
    }
}
