package bot.com.callbackDispatcher.handlers;

import bot.com.callbackDispatcher.CallbackHandler;
import bot.com.controller.MessageController;
import bot.com.service.MainMenuService;
import bot.com.service.MessageIdStorageService;
import bot.com.session.GlobalSessionManager;
import org.springframework.stereotype.Component;

@Component
public class CancelCreationCallbackHandler implements CallbackHandler {

    private final GlobalSessionManager globalSessionManager;
    private final MessageController messageController;
    private final MessageIdStorageService messageIdStorageService;
    private final MainMenuService mainMenuService;

    public CancelCreationCallbackHandler(GlobalSessionManager gsm, MessageController mc, MessageIdStorageService ms, MainMenuService mainMenuService) {
        this.globalSessionManager = gsm;
        this.messageController = mc;
        this.messageIdStorageService = ms;
        this.mainMenuService = mainMenuService;
    }

    @Override
    public boolean supports(String data) {
        return data.startsWith("CANCEL_CREATION");
    }

    @Override
    public void handle(long chatId, String data) {
        globalSessionManager.clearSession(chatId);
        messageController.editMessageText(chatId, messageIdStorageService.getMessageId(chatId), "❌ Создание поста отменено");
        try {
            Thread.sleep(2000);
        } catch (InterruptedException e) {
            throw new RuntimeException(e);
        }
        mainMenuService.sendMainMenu(chatId);
    }
}