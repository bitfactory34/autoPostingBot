package bot.com.callbackDispatcher;

import java.util.List;

public class CallbackDispatcher {

    private final List<CallbackHandler> handlers;

    public CallbackDispatcher(List<CallbackHandler> handlers) {
        this.handlers = handlers;
    }

    public void dispatch(long chatId, String data) {
        for (CallbackHandler handler : handlers) {
            if (handler.supports(data)) {
                handler.handle(chatId, data);
                return;
            }
        }
        System.out.println("❌ Неизвестный callback: " + data);
    }
}
