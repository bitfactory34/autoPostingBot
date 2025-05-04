package bot.com.callbackDispatcher.handlers;

import bot.com.callbackDispatcher.CallbackHandler;

import bot.com.service.CreatePostService;
import org.springframework.stereotype.Component;

@Component
public class AddPostCallbackHandler implements CallbackHandler {

    private final CreatePostService postCreateService;

    public AddPostCallbackHandler(CreatePostService postCreateService) {
        this.postCreateService = postCreateService;
    }

    @Override
    public boolean supports(String data) {
        return data.startsWith("ADD_POST");
    }

    @Override
    public void handle(long chatId, String data) {
        postCreateService.start(chatId);
    }
}