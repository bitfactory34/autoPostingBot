package bot.com.callbackDispatcher.handlers;

import bot.com.callbackDispatcher.CallbackHandler;
import bot.com.service.MainMenuService;
import bot.com.session.GlobalSessionManager;
import org.springframework.stereotype.Component;

@Component
public class MainMenuCallbackHandler implements CallbackHandler {

    private final GlobalSessionManager globalSessionManager;
    private final MainMenuService mainMenuService;

    public MainMenuCallbackHandler(GlobalSessionManager globalSessionManager,  MainMenuService mainMenuService) {
        this.globalSessionManager = globalSessionManager;
        this.mainMenuService = mainMenuService;
    }

    @Override
    public boolean supports(String data) {
        return data.startsWith("MAIN_MENU");
    }

    @Override
    public void handle(long chatId, String data) {
        if (globalSessionManager.hasSession(chatId)) {
            globalSessionManager.clearSession(chatId);
        }
        mainMenuService.sendMainMenu(chatId);
    }
}