package bot.com.repository;

import bot.com.model.Photo;
import bot.com.model.Post;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface PhotoRepository extends JpaRepository<Photo, Long> {
    List<Photo> findAllByPost(Post post);
    @Query("SELECT v.id FROM Video v WHERE v.fileId = :fileId")
    Long findIdByFileId(String fileId);
    @Query("SELECT v.fileId FROM Video v WHERE v.id IN :ids")
    List<String> findFileIdsByIds(@Param("ids") List<Long> ids);
}
