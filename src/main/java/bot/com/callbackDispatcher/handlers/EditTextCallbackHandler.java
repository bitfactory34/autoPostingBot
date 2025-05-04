package bot.com.callbackDispatcher.handlers;

import bot.com.callbackDispatcher.CallbackHandler;
import bot.com.service.PostEditService;
import org.springframework.stereotype.Component;

@Component
public class EditTextCallbackHandler implements CallbackHandler {

    private final PostEditService postEditService;

    public EditTextCallbackHandler(PostEditService postEditService) {
        this.postEditService = postEditService;
    }

    @Override
    public boolean supports(String data) {
        return data.startsWith("EDIT_TEXT");
    }

    @Override
    public void handle(long chatId, String data) {
        postEditService.editPostText(chatId);
    }
}