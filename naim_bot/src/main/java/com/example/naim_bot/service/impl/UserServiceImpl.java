package com.example.naim_bot.service.impl;

import com.example.naim_bot.entity.User;
import com.example.naim_bot.repository.UserRepository;
import com.example.naim_bot.service.UserService;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;
import org.telegram.telegrambots.meta.api.objects.Message;

import java.time.LocalDateTime;
import java.util.List;

@Service
@AllArgsConstructor
public class UserServiceImpl implements UserService {
    private final UserRepository userRepository;

    @Override
    public void UserInit(Message message) {
        Long chatId = message.getChatId();
        // Проверяем, существует ли пользователь
        if (!userRepository.existsByChatId(chatId)) {
            User user = new User();
            user.setChatId(chatId);
            user.setFirstName(message.getFrom().getFirstName());
            user.setUsername(message.getFrom().getUserName());
            user.setRegisteredAt(LocalDateTime.now());
            user.setIsActive(true); // По умолчанию активен

            userRepository.save(user); // Сохраняем нового пользователя
            System.out.println("Новый пользователь зарегистрирован: " + chatId);
        } else {
            System.out.println("Пользователь уже существует: " + chatId);
        }
    }

    @Override
    public List<Long> getAllUserIds() {
        return userRepository.findAllChatIds();
    }

}
