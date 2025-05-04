package bot.com.callbackDispatcher.handlers;

import bot.com.callbackDispatcher.CallbackHandler;
import bot.com.controller.MessageController;
import bot.com.service.MessageIdStorageService;
import bot.com.session.GlobalSessionManager;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

@Component
public class PostsMenuCallbackHandler implements CallbackHandler {

    private final GlobalSessionManager globalSessionManager;
    private final MessageController messageController;
    private final MessageIdStorageService messageIdStorageService;

    public PostsMenuCallbackHandler(GlobalSessionManager globalSessionManager,
                                    MessageController controller,
                                    MessageIdStorageService messageIdStorageService) {
        this.globalSessionManager = globalSessionManager;
        this.messageController = controller;
        this.messageIdStorageService = messageIdStorageService;
    }

    @Override
    public boolean supports(String data) {
        return data.startsWith("POSTS");
    }

    @Override
    public void handle(long chatId, String data) {
        if (globalSessionManager.hasSession(chatId)) {
            globalSessionManager.clearSession(chatId);
        }
        List<List<Map<String, Object>>> keyboard = List.of(
            List.of(messageController.button("Просмотр постов", "SHOW_POST:" + 0)),
            List.of(messageController.button("Добавить пост", "ADD_POST")),
            List.of(messageController.button("Парсинг поста", "PARSE_POST")),
            List.of(messageController.button("<<Назад", "MAIN_MENU"))
        );

        if (messageIdStorageService.hasMessageId(chatId)) {
            messageController.editMessageTextAndKeyboard(chatId, messageIdStorageService.getMessageId(chatId),
                    "Управление постами:", keyboard);
        } else {
            messageIdStorageService.saveMessageId(chatId,
                    messageController.sendMessageWithKeyboard(chatId, "Управление постами:", keyboard));
        }
    }
}