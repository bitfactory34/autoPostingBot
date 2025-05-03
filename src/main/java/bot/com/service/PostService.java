package bot.com.service;

import bot.com.controller.MessageController;
import bot.com.model.Photo;
import bot.com.model.Post;
import bot.com.model.Video;
import bot.com.repository.PhotoRepository;
import bot.com.repository.PostRepository;
import bot.com.repository.VideoRepository;
import bot.com.session.*;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
public class PostService {

    private final PostRepository postRepository;
    private final PhotoRepository photoRepository;
    private final VideoRepository videoRepository;
    private final MessageController messageController;
    private final PostScheduler postScheduler;
    private final PostViewSessionManager postViewSessionManager;
    private final MessageIdStorageService messageIdStorageService;

    public PostService(PostRepository postRepository, PhotoRepository photoRepository, VideoRepository videoRepository, MessageController messageController, @Lazy PostScheduler postScheduler, PostViewSessionManager postViewSessionManager, MessageIdStorageService messageIdStorageService) {
        this.postRepository = postRepository;
        this.photoRepository = photoRepository;
        this.videoRepository = videoRepository;
        this.messageController = messageController;
        this.postScheduler = postScheduler;
        this.postViewSessionManager = postViewSessionManager;
        this.messageIdStorageService = messageIdStorageService;
    }

    public void askForDeletion(long post, long chatId) {
       PostViewSession session = postViewSessionManager.getOrCreateSession(chatId);
       messageController.editMessageTextAndKeyboard(chatId, session.getMessageIdKeyboard(), "❗Вы уверены что хотите удлаить этот пост", List.of(List.of(messageController.button("\uD83D\uDDD1️ Удалить", "DONE_DELETION_POST:" + post), messageController.button("❌ Отменить", "CANCEL_DELETION_POST:" + post))));
    }

    public void deletePost(long chatId) {
        PostViewSession session = postViewSessionManager.getOrCreateSession(chatId);
        long postId = session.getPosts().get(session.getCurrentIndex());
        delete(postId);
        session.getPosts().remove(session.getCurrentIndex());
        messageController.editMessageText(chatId, session.getMessageIdKeyboard(), "✅Пост успешно удален");
        try {
            Thread.sleep(2000);
        } catch (InterruptedException e) {
            throw new RuntimeException(e);
        }
        showPosts(chatId, session.getCurrentIndex());
    }


    public void askForPublishing(long post, long chatId) {
        PostViewSession session = postViewSessionManager.getOrCreateSession(chatId);
        messageController.editMessageTextAndKeyboard(chatId, session.getMessageIdKeyboard(), "❗Вы уверены что хотите опубликовать этот пост", List.of(List.of(messageController.button("\uD83D\uDDD1️ Опубликовать", "DONE_PUBLISHING_POST:" + post), messageController.button("❌ Отменить", "CANCEL_PUBLISHING_POST:" + post))));
    }

    public void publishPost(long chatId) {
        PostViewSession session = postViewSessionManager.getOrCreateSession(chatId);
        long postId = session.getPosts().get(session.getCurrentIndex());

        // Удаляем старые сообщения, если есть
        Optional.ofNullable(session.getMessageIdPost())
                .ifPresent(ids -> ids.forEach(id -> messageController.deleteMessage(chatId, id)));

        System.out.println("📌 postId из сессии: " + postId);

        Optional<Post> currentPost = postRepository.findById(postId);

        if (currentPost.isPresent()) {
            System.out.println("✅ Такой пост есть: " + currentPost.get().getText());
            postScheduler.publishPost(currentPost.get());
            // Удаляем пост из очереди после публикации
            session.getPosts().remove(session.getCurrentIndex());
            messageController.editMessageTextAndKeyboard(chatId, session.getMessageIdKeyboard(), "Пост опубликован", List.of(List.of(messageController.button("Назад", "SHOW_POST:" + session.getCurrentIndex()))));
            delete(postId);
        } else {
            System.out.println("⛔ Пост с id " + postId + " не найден в базе!");
            // Временно: покажи все посты, чтобы убедиться
            System.out.println("🧪 Все посты в базе:");
            postRepository.findAll().forEach(p -> System.out.println(" - " + p.getId()));
        }
    }



    public void showPosts(long chatId, int postId) {
        PostViewSession session = postViewSessionManager.getOrCreateSession(chatId);
        if (session.getPosts().isEmpty()) {
            postViewSessionManager.clearSession(chatId, messageController);
            if (messageIdStorageService.hasMessageId(chatId)) {
                messageController.editMessageTextAndKeyboard(chatId, messageIdStorageService.getMessageId(chatId), "У вас нет постов", List.of(List.of(messageController.button("Назад", "POSTS"))));
            } else {
                messageIdStorageService.saveMessageId(chatId, messageController.sendMessageWithKeyboard(chatId, "У вас нет постов", List.of(List.of(messageController.button("Назад", "POSTS")))));
            }
            return;
        } else {
            if (messageIdStorageService.hasMessageId(chatId)) {
                messageController.deleteMessage(chatId, messageIdStorageService.getMessageId(chatId));
                messageIdStorageService.removeMessageId(chatId);
            }
        }

// Удаляем старые сообщения
        Optional.ofNullable(session.getMessageIdPost()).ifPresent(ids -> ids.forEach(id -> messageController.deleteMessage(chatId, id)));

        Optional.ofNullable(session.getMessageIdKeyboard()).ifPresent(id -> messageController.deleteMessage(chatId, id));

// Загружаем пост
        Post post = postRepository.findPostById(session.getPosts().get(postId));
        List<String> photos = post.getPhotos().stream().map(Photo::getFileId).toList();
        List<String> videos = post.getVideos().stream().map(Video::getFileId).toList();
        session.setMessageIdPost(messageController.sendMessage(chatId, photos, videos, post.getText()));

// Клавиатура
        List<List<Map<String, Object>>> keyboard = new ArrayList<>();

// Строка с "Предыдущий" и "Следующий"
        List<Map<String, Object>> navButtons = new ArrayList<>();
        if (postId > 0) navButtons.add(messageController.button("◀ Предыдущий", "SHOW_POST:" + (postId - 1)));
        if (postId < session.getPosts().size() - 1)
            navButtons.add(messageController.button("Следующий ▶", "SHOW_POST:" + (postId + 1)));
        if (!navButtons.isEmpty()) keyboard.add(navButtons);

// Всегда добавляем эти действия
        keyboard.add(List.of(messageController.button("\uD83D\uDE80 Опубликовать", "PUBLISH_POST:" + postId), messageController.button("✏️ Изменить", "EDIT_POST:" + postId)));
        keyboard.add(List.of(messageController.button("\uD83D\uDDD1 Удалить", "DELETE_POST:" + postId), messageController.button("↩ Вернуться", "POSTS")));

// Отправляем клавиатуру
        long messageId = messageController.sendMessageWithKeyboard(chatId, "Выберите действие для поста:", keyboard);
        session.setMessageIdKeyboard(messageId);

    }


    public List<Photo> getPhotosByPost(Post post) {
        return photoRepository.findAllByPost(post);
    }

    public Post getPost(long postId) {
        return postRepository.findById(postId).orElse(null);
    }

    public List<Video> getVideosByPost(Post post) {
        return videoRepository.findAllByPost(post);
    }

    public List<Post> getAllPosts() {
        return postRepository.findAllByOrderByIdAsc();
    }

    public void delete(long postId) {
        Post post = postRepository.findById(postId).orElse(null);
        if (post == null) return;
        postRepository.deleteById(postId);
    }

    public Post savePost(Post post) {
        return postRepository.save(post);
    }

    public void savePhoto(String fileId, Post post) {
        Photo photo = new Photo();
        photo.setFileId(fileId);
        photo.setPost(post);
        photoRepository.save(photo);
    }

    public void saveVideo(String fileId, Post post) {
        Video video = new Video();
        video.setFileId(fileId);
        video.setPost(post);
        videoRepository.save(video);
    }


}


