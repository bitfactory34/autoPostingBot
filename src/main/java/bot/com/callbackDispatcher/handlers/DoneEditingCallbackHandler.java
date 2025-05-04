package bot.com.callbackDispatcher.handlers;

import bot.com.callbackDispatcher.CallbackHandler;
import bot.com.service.PostEditService;
import org.springframework.stereotype.Component;

@Component
public class DoneEditingCallbackHandler implements CallbackHandler {

    private final PostEditService postEditService;

    public DoneEditingCallbackHandler(PostEditService postEditService) {
        this.postEditService = postEditService;
    }

    @Override
    public boolean supports(String data) {
        return data.startsWith("DONE_EDITING");
    }

    @Override
    public void handle(long chatId, String data) {
        postEditService.savePostAfterEditing(chatId);
    }
}
