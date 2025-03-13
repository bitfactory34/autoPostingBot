package bot.com.repository;

import bot.com.model.Post;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PostRepository extends JpaRepository<Post, Long> {
    Optional<Post> findFirstByOrderByIdAsc();
    List<Post> findAllByOrderByIdAsc();
}
