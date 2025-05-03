package bot.com.session;

import bot.com.controller.MessageController;

public interface Session {
    Long getChatId();
    void finish(MessageController messageController);
}
