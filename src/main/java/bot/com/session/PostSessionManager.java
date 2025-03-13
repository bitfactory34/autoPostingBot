package bot.com.session;

import org.hibernate.annotations.Comment;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;


@Component
public class PostSessionManager {
    private final Map<Long, PostCreationSession> sessions = new ConcurrentHashMap<>();

    public PostCreationSession getSession(Long userId) {
        return sessions.get(userId);
    }

    public void startSession(Long userId) {
        sessions.put(userId, new PostCreationSession(userId));
    }

    public void endSession(Long userId) {
        sessions.remove(userId);
    }

    public boolean hasSession(Long userId) {
        return sessions.containsKey(userId);
    }
}
