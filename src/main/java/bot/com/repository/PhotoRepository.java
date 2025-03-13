package bot.com.repository;

import bot.com.model.Photo;
import bot.com.model.Post;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PhotoRepository extends JpaRepository<Photo, Long> {
    List<Photo> findAllByPost(Post post);
}
