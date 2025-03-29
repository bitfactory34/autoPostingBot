package bot.com.session;

import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Getter
@Setter
public class EditPostSession {
    private Long userId;
    private Long postId;

    private String newText;
    private Map<Long, String> newPhotos = new HashMap<>();
    private Map<Long, String> newVideos = new HashMap<>();

    private boolean isWaitingForMedia;

    public EditPostSession(Long userId, Long postId) {
        this.userId = userId;
        this.postId = postId;
    }
}
