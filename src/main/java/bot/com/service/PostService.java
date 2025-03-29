package bot.com.service;

import bot.com.model.Photo;
import bot.com.model.Post;
import bot.com.model.Video;
import bot.com.repository.PhotoRepository;
import bot.com.repository.PostRepository;
import bot.com.repository.VideoRepository;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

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

    public long getPhotoByFileId(String fileId) {
        return photoRepository.findIdByFileId(fileId);
    }

    public long getVideoByFileId(String fileId) {
        return videoRepository.findIdByFileId(fileId);
    }

    public void deleteVideo(long videoId) {
        videoRepository.deleteById(videoId);
    }

    public void deletePhoto(long photoId) {
        photoRepository.deleteById(photoId);
    }

    public Post savePost(Post post) {
        return postRepository.save(post);
    }

    public long savePhoto(String fileId, Post post) {
        Photo photo = new Photo();
        photo.setFileId(fileId);
        photo.setPost(post);
        photoRepository.save(photo);
        return photo.getId();
    }

    public List<String> getAllPhotosById(List<Long> photoIds) {
        return photoRepository.findFileIdsByIds(photoIds);
    }

    public List<String> getAllVideosById(List<Long> videoIds) {
        return videoRepository.findFileIdsByIds(videoIds);
    }

    public long saveVideo(String fileId, Post post) {
        Video video = new Video();
        video.setFileId(fileId);
        video.setPost(post);
        videoRepository.save(video);
        return video.getId();
    }


}


