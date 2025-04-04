package bot.com.session;

import lombok.Getter;
import lombok.Setter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Getter
@Setter
public class EditPostSession {
    private Long chatId;
    private Long postId;

    private String newText;
    private Map<Long, String> newPhotos = new HashMap<>();
    private Map<Long, String> newVideos = new HashMap<>();
    private List<Long> messageIdPost;
    private Long messageIdKeyboard;

    private boolean isWaitingForMedia;

    public EditPostSession(Long userId, Long postId) {
        this.chatId = userId;
        this.postId = postId;
    }
}
