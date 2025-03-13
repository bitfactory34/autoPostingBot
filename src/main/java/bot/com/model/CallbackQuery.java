package bot.com.model;

import lombok.Getter;
import lombok.Setter;

@Setter
@Getter
public class CallbackQuery {
    private TelegramUpdate.Message message;
    private String data;
}
