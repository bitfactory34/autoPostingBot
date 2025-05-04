package bot.com.session;

import bot.com.controller.MessageController;
import bot.com.service.PostService;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Data
public class PostViewSession implements Session {
    private final long chatId;

    private int currentIndex = 0;
    private List<Long> messageIdPost;
    private Long messageIdKeyboard;
    private ArrayList<Long> posts = new ArrayList<>();

    public PostViewSession(long chatId, PostService postService) {
        this.chatId = chatId;
        postService.getAllPosts().forEach(post -> posts.add(post.getId()));
    }

    @Override
    public Long getChatId() {
        return chatId;
    }

    @Override
    public void finish(MessageController messageController) {
        Optional.ofNullable(getMessageIdPost()).ifPresent(ids -> ids.forEach(id -> messageController.deleteMessage(chatId, id)));
        Optional.ofNullable(getMessageIdKeyboard()).ifPresent(id -> messageController.deleteMessage(chatId, id));
    }
}
