package bot.com.service;

import bot.com.model.Photo;
import bot.com.model.Post;
import bot.com.model.TelegramUpdate;
import bot.com.model.Video;
import bot.com.repository.PhotoRepository;
import bot.com.repository.PostRepository;
import bot.com.repository.VideoRepository;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
public class PostService {

    private final PostRepository postRepository;
    private final PhotoRepository photoRepository;
    private final VideoRepository videoRepository;

    public PostService(PostRepository postRepository, PhotoRepository photoRepository, VideoRepository videoRepository) {
        this.postRepository = postRepository;
        this.photoRepository = photoRepository;
        this.videoRepository = videoRepository;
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

    public void deletePost(long postId) {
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


