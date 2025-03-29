package bot.com.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Getter
@Setter
public class BotSettings {
    @Id
    private Long id = 1L;

    private Long lastPostTime;        // millis
    private Long postInterval;
}
