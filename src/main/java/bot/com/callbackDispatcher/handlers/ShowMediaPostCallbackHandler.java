package bot.com.callbackDispatcher.handlers;

import bot.com.callbackDispatcher.CallbackHandler;
import bot.com.service.PostEditService;
import org.springframework.stereotype.Component;

@Component
public class ShowMediaPostCallbackHandler implements CallbackHandler {

    private final PostEditService postEditService;

    public ShowMediaPostCallbackHandler(PostEditService postEditService) {
        this.postEditService = postEditService;
    }

    @Override
    public boolean supports(String data) {
        return data.startsWith("SHOW_MEDIA_POST:");
    }

    @Override
    public void handle(long chatId, String data) {
        int index = Integer.parseInt(data.split(":")[1]);
        postEditService.showPostMedia(chatId, index);
    }
}