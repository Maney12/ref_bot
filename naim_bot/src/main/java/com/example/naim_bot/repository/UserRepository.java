package com.example.naim_bot.repository;

import com.example.naim_bot.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface UserRepository extends JpaRepository<User, Long> {
    // Правильный запрос для получения всех chatId
    @Query("SELECT u.chatId FROM User u WHERE u.isActive = true")
    List<Long> findAllChatIds(); // Имя метода должно соответствовать запросу

    // Проверить, существует ли пользователь с таким chatId
    boolean existsByChatId(Long chatId);
}
