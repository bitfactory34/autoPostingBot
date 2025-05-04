package bot.com.callbackDispatcher.handlers;

import bot.com.callbackDispatcher.CallbackHandler;
import bot.com.service.PostEditService;
import org.springframework.stereotype.Component;

@Component
public class EditPostCallbackHandler implements CallbackHandler {

    private final PostEditService postEditService;

    public EditPostCallbackHandler(PostEditService postEditService) {
        this.postEditService = postEditService;
    }

    @Override
    public boolean supports(String data) {
        return data.startsWith("EDIT_POST:");
    }

    @Override
    public void handle(long chatId, String data) {
        int postId = Integer.parseInt(data.split(":")[1]);
        postEditService.startEditingPost(postId, chatId);
    }
}