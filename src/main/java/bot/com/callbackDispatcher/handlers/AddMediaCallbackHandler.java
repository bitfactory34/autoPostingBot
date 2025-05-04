package bot.com.callbackDispatcher.handlers;

import bot.com.callbackDispatcher.CallbackHandler;
import bot.com.service.PostEditService;
import org.springframework.stereotype.Component;

@Component
public class AddMediaCallbackHandler implements CallbackHandler {

    private final PostEditService postEditService;

    public AddMediaCallbackHandler(PostEditService postEditService) {
        this.postEditService = postEditService;
    }

    @Override
    public boolean supports(String data) {
        return data.startsWith("ADD_MEDIA");
    }

    @Override
    public void handle(long chatId, String data) {
        postEditService.addMediaToPost(chatId);
    }
}