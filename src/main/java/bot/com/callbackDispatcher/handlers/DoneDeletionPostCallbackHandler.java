package bot.com.callbackDispatcher.handlers;

import bot.com.callbackDispatcher.CallbackHandler;
import bot.com.service.PostService;
import org.springframework.stereotype.Component;

@Component
public class DoneDeletionPostCallbackHandler implements CallbackHandler {

    private final PostService postService;

    public DoneDeletionPostCallbackHandler(PostService postService) {
        this.postService = postService;
    }

    @Override
    public boolean supports(String data) {
        return data.startsWith("DONE_DELETION_POST");
    }

    @Override
    public void handle(long chatId, String data) {
        postService.deletePost(chatId);
    }
}