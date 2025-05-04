package bot.com.callbackDispatcher.handlers;

import bot.com.callbackDispatcher.CallbackHandler;

import bot.com.service.CreatePostService;
import org.springframework.stereotype.Component;

@Component
public class ParsePostCallbackHandler implements CallbackHandler {

    private final CreatePostService createPostService;

    public ParsePostCallbackHandler(CreatePostService createPostService) {
        this.createPostService = createPostService;
    }

    @Override
    public boolean supports(String data) {
        return data.startsWith("PARSE_POST");
    }

    @Override
    public void handle(long chatId, String data) {
        createPostService.parse(chatId);
    }
}