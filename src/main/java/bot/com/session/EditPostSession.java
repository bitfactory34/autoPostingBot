package bot.com.session;

import bot.com.controller.MessageController;
import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Getter
@Setter
public class EditPostSession implements Session{
    private long chatId;
    private long postId;

    private String newText;
    private List<Long> messageIdPost;
    private long messageIdKeyboard;
    private List<String> photos = new ArrayList<>();
    private List<String> videos = new ArrayList<>();

    public EditPostSession(Long chatId, long postId) {
        this.chatId = chatId;
        this.postId = postId;
    }

    @Override
    public Long getChatId() {
        return chatId;
    }

    @Override
    public void finish(MessageController messageController) {
        Optional.ofNullable(getMessageIdPost()).ifPresent(ids -> ids.forEach(id -> messageController.deleteMessage(chatId, id)));
        Optional.of(getMessageIdKeyboard()).ifPresent(id -> messageController.deleteMessage(chatId, id));

    }

}
