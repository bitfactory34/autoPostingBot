package bot.com.callbackDispatcher;

public interface CallbackHandler {
    boolean supports(String callbackData);
    void handle(long chatId, String data);
}
