package bot.com.repository;


import org.springframework.data.jpa.repository.JpaRepository;

import bot.com.model.UserMessage;

public interface UserMessageRepository extends JpaRepository<UserMessage, Long> {
}
