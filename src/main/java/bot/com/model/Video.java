package bot.com.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;


@Getter
@Setter
@Entity
public class Video {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String fileId;

    @ManyToOne
    @JoinColumn(name = "post_id", nullable = false)
    private Post post;

    // геттеры, сеттеры и т.д.
}
