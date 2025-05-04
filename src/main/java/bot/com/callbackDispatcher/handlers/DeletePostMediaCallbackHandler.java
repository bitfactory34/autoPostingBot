package bot.com.callbackDispatcher.handlers;

import bot.com.callbackDispatcher.CallbackHandler;
import bot.com.service.PostEditService;
import org.springframework.stereotype.Component;

@Component
public class DeletePostMediaCallbackHandler implements CallbackHandler {

    private final PostEditService postEditService;

    public DeletePostMediaCallbackHandler(PostEditService postEditService) {
        this.postEditService = postEditService;
    }

    @Override
    public boolean supports(String data) {
        return data.startsWith("DELETE_POST_MEDIA");
    }

    @Override
    public void handle(long chatId, String data) {
        int index = Integer.parseInt(data.split(":")[1]);
        postEditService.deleteMedia(chatId, index);
    }
}