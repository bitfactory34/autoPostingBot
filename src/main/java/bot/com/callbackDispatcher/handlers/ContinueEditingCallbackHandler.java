package bot.com.callbackDispatcher.handlers;

import bot.com.callbackDispatcher.CallbackHandler;
import bot.com.service.PostEditService;
import org.springframework.stereotype.Component;

@Component
public class ContinueEditingCallbackHandler implements CallbackHandler {

    private final PostEditService postEditService;

    public ContinueEditingCallbackHandler(PostEditService postEditService) {
        this.postEditService = postEditService;
    }

    @Override
    public boolean supports(String data) {
        return data.startsWith("CONTINUE_EDITING");
    }

    @Override
    public void handle(long chatId, String data) {
        postEditService.showMainMenuEditing(chatId);
    }
}