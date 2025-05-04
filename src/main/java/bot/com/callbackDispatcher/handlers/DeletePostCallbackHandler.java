package bot.com.callbackDispatcher.handlers;

import bot.com.callbackDispatcher.CallbackHandler;
import bot.com.service.PostService;
import org.springframework.stereotype.Component;

@Component
public class DeletePostCallbackHandler implements CallbackHandler {

    private final PostService postService;

    public DeletePostCallbackHandler(PostService postService) {
        this.postService = postService;
    }

    @Override
    public boolean supports(String data) {
        return data.startsWith("DELETE_POST:");
    }

    @Override
    public void handle(long chatId, String data) {
        long postId = Long.parseLong(data.split(":")[1]);
        postService.askForDeletion(postId, chatId);
    }
}