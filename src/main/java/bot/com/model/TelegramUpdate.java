package bot.com.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
public class TelegramUpdate {
    private Message message;
    @JsonProperty("callback_query")
    private CallbackQuery callbackQuery; // <- callback

    @Getter
    @Setter
    public static class Message {
        private long message_id;
        private Chat chat;
        private String text;
        private List<PhotoSize> photo;
        private Video video;
        private String caption;

        @JsonProperty("media_group_id")
        private String mediaGroupId;
    }

    @Getter
    @Setter
    public static class Chat {
        private long id;
    }

    @Getter
    @Setter
    public static class PhotoSize {
        private String file_id;
    }

    @Getter
    @Setter
    public static class Video {
        private String file_id;
    }

    @Getter
    @Setter
    public static class CallbackQuery {
        private String id;
        private From from;
        private Message message;
        private String data;
    }

    @Getter
    @Setter
    public static class From {
        private long id;
    }
}
