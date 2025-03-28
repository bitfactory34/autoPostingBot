package bot.com.session;

import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
public class EditPostSession {
    private Long userId;
    private Long postId;

    private String newText;
    private List<String> newPhotos = new ArrayList<>();
    private List<String> newVideos = new ArrayList<>();

    private boolean waitingForText = false;
    private boolean waitingForPhoto = false;
    private boolean waitingForVideo = false;

    public EditPostSession(Long userId, Long postId) {
        this.userId = userId;
        this.postId = postId;
    }

    public void resetFlags() {
        waitingForText = false;
        waitingForPhoto = false;
        waitingForVideo = false;
    }
}
