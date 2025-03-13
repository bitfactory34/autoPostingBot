package bot.com.session;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;


public class PostCreationSession {
    private Long userId;
    private String text;
    private List<String> photoFileIds = new ArrayList<>();
    private List<String> videoFileIds = new ArrayList<>();
    private boolean waitingForText = true;
    private boolean waitingForMedia = false;

    public PostCreationSession(Long userId) {
        this.userId = userId;
    }

    public Long getUserId() {
        return userId;
    }

    public String getText() {
        return text;
    }

    public void setText(String text) {
        this.text = text;
        this.waitingForText = false;
        this.waitingForMedia = true;
    }

    public List<String> getPhotoFileIds() {
        return photoFileIds;
    }

    public List<String> getVideoFileIds() {
        return videoFileIds;
    }

    public boolean isWaitingForText() {
        return waitingForText;
    }

    public boolean isWaitingForMedia() {
        return waitingForMedia;
    }

    public void addPhoto(String fileId) {
        this.photoFileIds.add(fileId);
    }

    public void addVideo(String fileId) {
        this.videoFileIds.add(fileId);
    }

    public boolean isComplete() {
        return !waitingForText && !photoFileIds.isEmpty() && !videoFileIds.isEmpty();
    }
}
