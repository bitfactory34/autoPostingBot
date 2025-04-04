package bot.com.session;

import bot.com.model.Post;
import lombok.Data;

import java.util.List;

@Data
public class PostViewSession {
    private int currentIndex = 0;
    private List<Long> messageIdPost;
    private Long messageIdKeyboard;
    private List<Post> posts;
}
