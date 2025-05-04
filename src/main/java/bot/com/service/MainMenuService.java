package bot.com.service;

import bot.com.controller.MessageController;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

@Service
public class MainMenuService {
    private final MessageController messageController;
    private final MessageIdStorageService messageIdStorageService;

    public MainMenuService(MessageController messageController, MessageIdStorageService messageIdStorageService) {
        this.messageController = messageController;
        this.messageIdStorageService = messageIdStorageService;
    }

    public void sendMainMenu(long chatId) {
        List<List<Map<String, Object>>> keyboard = List.of(
                List.of(messageController.button("Админ-панель", "ADMIN_COMMANDS")),
                List.of(messageController.button("Посты", "POSTS"))
        );

        if (messageIdStorageService.hasMessageId(chatId)) {
            long messageId = messageIdStorageService.getMessageId(chatId);
            messageController.editMessageTextAndKeyboard(chatId, messageId, "Выберите, с чем хотите работать:", keyboard);
        } else {
            long newMessageId = messageController.sendMessageWithKeyboard(chatId, "Выберите, с чем хотите работать:", keyboard);
            messageIdStorageService.saveMessageId(chatId, newMessageId);
        }
    }
}
