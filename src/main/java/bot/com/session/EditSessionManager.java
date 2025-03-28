package bot.com.session;

import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class EditSessionManager {
    private final Map<Long, EditPostSession> sessions = new ConcurrentHashMap<>();

    public void startSession(Long userId, Long postId) {
        sessions.put(userId, new EditPostSession(userId, postId));
    }

    public EditPostSession getSession(Long userId) {
        return sessions.get(userId);
    }

    public void endSession(Long userId) {
        sessions.remove(userId);
    }

    public boolean hasSession(Long userId) {
        return sessions.containsKey(userId);
    }
}
