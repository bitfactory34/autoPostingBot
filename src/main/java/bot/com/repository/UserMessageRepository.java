package bot.com.repository;


import org.springframework.data.jpa.repository.JpaRepository;

import bot.com.model.UserMessage;

import java.util.Optional;

public interface UserMessageRepository extends JpaRepository<UserMessage, Long> {
    Optional<UserMessage> findFirstByOrderByIdAsc();
}
