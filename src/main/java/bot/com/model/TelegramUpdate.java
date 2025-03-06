package bot.com.model;

import lombok.Getter;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
public class TelegramUpdate {
    private Message message;

    @Getter
    @Setter
    public static class Message {
        private long message_id;
        private Chat chat;
        private String text;
        private List<PhotoSize> photo;
        private Video video;
    }

    @Getter
    @Setter
    public static class Chat {
        private long id;
        private String username;
    }

    @Getter
    @Setter
    public static class PhotoSize {
        private String file_id;
        private int width;
        private int height;
    }

    @Getter
    @Setter
    public static class Video {
        private String file_id;
        private int width;
        private int height;
        private int duration;
    }
}
