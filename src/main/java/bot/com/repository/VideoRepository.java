package bot.com.repository;

import bot.com.model.Video;
import bot.com.model.Post;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface VideoRepository extends JpaRepository<Video, Long> {
    List<Video> findAllByPost(Post post);
}
