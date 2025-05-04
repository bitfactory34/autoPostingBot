package bot.com.callbackDispatcher.handlers;

import bot.com.callbackDispatcher.CallbackHandler;
import bot.com.service.PostService;
import org.springframework.stereotype.Component;

@Component
public class PublishPostCallbackHandler implements CallbackHandler {

    private final PostService postService;

    public PublishPostCallbackHandler(PostService postService) {
        this.postService = postService;
    }

    @Override
    public boolean supports(String data) {
        return data.startsWith("PUBLISH_POST:");
    }

    @Override
    public void handle(long chatId, String data) {
        long postId = Long.parseLong(data.split(":")[1]);
        postService.askForPublishing(postId, chatId);
    }
}