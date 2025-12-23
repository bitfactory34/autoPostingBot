package bot.com.callbackDispatcher;

public interface CallbackHandler {
    boolean supports(String data);
    void handle(long chatId, String data);
}
