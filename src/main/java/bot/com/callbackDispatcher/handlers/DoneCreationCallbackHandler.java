package bot.com.callbackDispatcher.handlers;

import bot.com.callbackDispatcher.CallbackHandler;

import bot.com.service.CreatePostService;
import org.springframework.stereotype.Component;

@Component
public class DoneCreationCallbackHandler implements CallbackHandler {

    private final CreatePostService postCreateService;

    public DoneCreationCallbackHandler(CreatePostService postCreateService) {
        this.postCreateService = postCreateService;
    }

    @Override
    public boolean supports(String data) {
        return data.startsWith("DONE_CREATION");
    }

    @Override
    public void handle(long chatId, String data) {
        postCreateService.endCreation(chatId);
    }
}