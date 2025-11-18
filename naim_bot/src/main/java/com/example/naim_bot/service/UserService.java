package com.example.naim_bot.service;

import org.telegram.telegrambots.meta.api.objects.Message;

import java.util.List;

public interface UserService {
    void UserInit(Message message);

    List<Long> getAllUserIds();
}
