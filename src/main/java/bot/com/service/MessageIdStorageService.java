package bot.com.service;

import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class MessageIdStorageService {

    private final Map<Long, Long> messageIdMap = new ConcurrentHashMap<>();

    public void saveMessageId(long chatId, long messageId) {
        messageIdMap.put(chatId, messageId);
    }

    public long getMessageId(long chatId) {
        return messageIdMap.get(chatId);
    }

    public void removeMessageId(long chatId) {
        messageIdMap.remove(chatId);
    }

    public boolean hasMessageId(long chatId) {
        return messageIdMap.containsKey(chatId);
    }
}
