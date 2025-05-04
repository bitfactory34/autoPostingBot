package bot.com.callbackDispatcher.handlers;

import bot.com.callbackDispatcher.CallbackHandler;
import bot.com.service.PostService;
import bot.com.session.GlobalSessionManager;
import bot.com.session.PostViewSession;
import org.springframework.stereotype.Component;

@Component
public class CancelDeletionPostCallbackHandler implements CallbackHandler {

    private final PostService postService;
    private final GlobalSessionManager sessionManager;

    public CancelDeletionPostCallbackHandler(PostService postService, GlobalSessionManager sessionManager) {
        this.postService = postService;
        this.sessionManager = sessionManager;
    }

    @Override
    public boolean supports(String data) {
        return data.startsWith("CANCEL_DELETION_POST:");
    }

    @Override
    public void handle(long chatId, String data) {
        int postId = Integer.parseInt(data.split(":")[1]);
        if (!sessionManager.hasSession(chatId, PostViewSession.class)) sessionManager.startSession(new PostViewSession(chatId, postService));
        postService.showPosts(chatId, postId);
    }
}