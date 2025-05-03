package bot.com.repository;

import bot.com.model.Post;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PostRepository extends JpaRepository<Post, Long> {
    Post findFirstByOrderByIdAsc();
    List<Post> findAllByOrderByIdAsc();
    Post findPostById(long id);
}
