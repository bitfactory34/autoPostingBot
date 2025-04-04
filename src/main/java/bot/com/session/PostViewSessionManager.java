package bot.com.session;

import bot.com.controller.MessageController;
import bot.com.model.Post;
import bot.com.repository.PostRepository;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class PostViewSessionManager {
    private final Map<Long, PostViewSession> sessions = new ConcurrentHashMap<>();
    private final PostRepository postRepository;

    public PostViewSessionManager(PostRepository postRepository) {
        this.postRepository = postRepository;
    }

    public PostViewSession getOrCreateSession(long chatId) {
        return sessions.computeIfAbsent(chatId, id -> {
            PostViewSession session = new PostViewSession();
            List<Post> posts = postRepository.findAll();
            session.setPosts(posts);
            return session;
        });
    }

    public void clearSession(long chatId, MessageController messageController) {
        PostViewSession session = sessions.remove(chatId);
        if (session == null) return;

        // Удаляем сообщения с медиа
        if (session.getMessageIdPost() != null) {
            session.getMessageIdPost().forEach(messageId -> messageController.deleteMessage(chatId, messageId));
        }

        // Удаляем сообщение с клавиатурой
        if (session.getMessageIdKeyboard() != null) {
            messageController.deleteMessage(chatId, session.getMessageIdKeyboard());
        }
    }


    public boolean hasSession(Long userId) {
        return sessions.containsKey(userId);
    }
}
