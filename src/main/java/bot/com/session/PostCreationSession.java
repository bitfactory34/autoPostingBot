package bot.com.session;

import lombok.Getter;
import lombok.Setter;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
public class PostCreationSession {
    private Long userId;
    private String text;
    private List<String> photoFileIds = new ArrayList<>();
    private List<String> videoFileIds = new ArrayList<>();
    private boolean waitingForMedia = false;

    public PostCreationSession(Long userId) {
        this.userId = userId;
    }

    public void addPhoto(String fileId) {
        this.photoFileIds.add(fileId);
    }

    public void addVideo(String fileId) {
        this.videoFileIds.add(fileId);
    }

}
