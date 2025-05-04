package bot.com.callbackDispatcher.handlers;

import bot.com.callbackDispatcher.CallbackHandler;
import bot.com.service.PostService;
import org.springframework.stereotype.Component;

@Component
public class DonePublishingPostCallbackHandler implements CallbackHandler {

    private final PostService postService;

    public DonePublishingPostCallbackHandler(PostService postService) {
        this.postService = postService;
    }

    @Override
    public boolean supports(String data) {
        return data.startsWith("DONE_PUBLISHING_POST");
    }

    @Override
    public void handle(long chatId, String data) {
        postService.publishPost(chatId);
    }
}