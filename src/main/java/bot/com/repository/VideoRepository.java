package bot.com.repository;

import bot.com.model.Video;
import bot.com.model.Post;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface VideoRepository extends JpaRepository<Video, Long> {
    List<Video> findAllByPost(Post post);
    @Query("SELECT p.id FROM Photo p WHERE p.fileId = :fileId")
    Long findIdByFileId(String fileId);
    @Query("SELECT p.fileId FROM Photo p WHERE p.id IN :ids")
    List<String> findFileIdsByIds(@Param("ids") List<Long> ids);
}
