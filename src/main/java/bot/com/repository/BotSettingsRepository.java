package bot.com.repository;

import bot.com.model.BotSettings;
import org.jetbrains.annotations.NotNull;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface BotSettingsRepository extends JpaRepository<BotSettings, Long> {
    Optional<BotSettings> findTopByOrderByIdDesc();
}
