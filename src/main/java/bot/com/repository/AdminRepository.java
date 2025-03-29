package bot.com.repository;

import bot.com.model.Admin;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AdminRepository extends JpaRepository<Admin, Long> {
    boolean existsByTelegramId(Long telegramId);
}
