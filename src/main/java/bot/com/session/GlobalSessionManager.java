package bot.com.session;

import bot.com.controller.MessageController;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class GlobalSessionManager {

    private final Map<Long, Session> sessions = new ConcurrentHashMap<>();
    private final MessageController messageController;

    public GlobalSessionManager(MessageController messageController) {
        this.messageController = messageController;
    }

    public void startSession(Session session) {
        sessions.put(session.getChatId(), session);
    }

    public void clearSession(Long chatId) {
        sessions.get(chatId).finish(messageController);
        sessions.remove(chatId);
    }

    public boolean hasSession(Long chatId) {
        return sessions.containsKey(chatId);
    }
    public <T extends Session> boolean hasSession(Long chatId, Class<T> type) {
        Session session = sessions.get(chatId);
        return type.isInstance(session);
    }


    public <T extends Session> Optional<T> getSession(Long chatId, Class<T> type) {
        Session session = sessions.get(chatId);
        if (type.isInstance(session)) {
            return Optional.of(type.cast(session));
        }
        return Optional.empty();
    }
}
