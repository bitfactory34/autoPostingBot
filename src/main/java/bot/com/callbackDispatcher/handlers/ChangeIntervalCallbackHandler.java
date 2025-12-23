package bot.com.callbackDispatcher.handlers;

import bot.com.callbackDispatcher.CallbackHandler;
import bot.com.service.AdminService;
import bot.com.controller.MessageController;
import bot.com.service.MessageIdStorageService;
import org.springframework.stereotype.Component;

@Component
public class ChangeIntervalCallbackHandler implements CallbackHandler {

    private final AdminService adminService;
    private final MessageController messageController;
    private final MessageIdStorageService messageIdStorageService;

    public ChangeIntervalCallbackHandler(AdminService adminService, MessageController messageController, MessageIdStorageService messageIdStorageService) {
        this.adminService = adminService;
        this.messageController = messageController;
        this.messageIdStorageService = messageIdStorageService;
    }

    @Override
    public boolean supports(String data) {
        return data.equals("CHANGE_INTERVAL");
    }

    @Override
    public void handle(long chatId, String data) {
        messageController.editMessageText(chatId,messageIdStorageService.getMessageId(chatId) ,"Введите новый интервал в минутах. Примеры: 60, 1ч 30м, 45м.");
        messageController.waitForMessage(chatId, message -> {
            adminService.setInterval(chatId, message.getText());
            messageController.deleteMessage(chatId, message.getMessage_id());
        });
    }
}
