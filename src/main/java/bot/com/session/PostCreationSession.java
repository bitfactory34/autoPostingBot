package bot.com.session;

import bot.com.controller.MessageController;
import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
public class PostCreationSession implements Session {
    private long chatId;
    private String text;
    private List<String> photoFileIds = new ArrayList<>();
    private List<String> videoFileIds = new ArrayList<>();
    private boolean waitingForMedia = false;

    public PostCreationSession(Long chatId) {
        this.chatId = chatId;
    }

    public int getPhotoFilesLength() {
        return photoFileIds.size();
    }

    public int getVideoFilesLength() {
        return videoFileIds.size();
    }

    public void addPhoto(String fileId) {
        this.photoFileIds.add(fileId);
    }

    public void addVideo(String fileId) {
        this.videoFileIds.add(fileId);
    }

    @Override
    public Long getChatId() {
        return chatId;
    }

    @Override
    public void finish(MessageController messageController) {

    }
}
