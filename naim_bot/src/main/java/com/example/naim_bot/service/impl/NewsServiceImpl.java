package com.example.naim_bot.service.impl;


import com.example.naim_bot.bots.ReferralBot;
import com.example.naim_bot.service.NewsService;
import com.example.naim_bot.service.UserService;
import com.example.naim_bot.utils.NewsDraft;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.telegram.telegrambots.meta.api.methods.send.SendPhoto;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.InlineKeyboardMarkup;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.buttons.InlineKeyboardButton;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;

import java.io.ByteArrayInputStream;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor // Только final поля
public class NewsServiceImpl implements NewsService {

    private final UserService userService;
    private final ReferralBot referralBot;

    @Value("${default.button.text}")
    private final String defaultButtonText = "Больше вакансий"; // Не final — не будет в конструкторе

    @Value("${default.button.url}")
    private String defaultButtonUrl; // Не final — не будет в конструкторе


    @Override
    public void broadcastNews(NewsDraft newsDraft) {
        List<Long> userIds = userService.getAllUserIds();
        for (Long userId : userIds) {
            if (newsDraft.getPhotoData() != null) {
                sendPhotoWithCaption(userId, newsDraft);
            } else {
                sendTextMessage(userId, newsDraft);
            }
        }
    }

    private void sendPhotoWithCaption(Long chatId, NewsDraft draft) {
        SendPhoto photoMessage = new SendPhoto();
        photoMessage.setChatId(chatId.toString());
        photoMessage.setPhoto(new org.telegram.telegrambots.meta.api.objects.InputFile(
                new ByteArrayInputStream(draft.getPhotoData()), "photo.jpg"
        ));
        photoMessage.setCaption("📢 " + draft.getText());

        InlineKeyboardMarkup markup = createMarkup(draft);
        if (markup != null) {
            photoMessage.setReplyMarkup(markup);
        }

        try {
            referralBot.execute(photoMessage);
        } catch (TelegramApiException e) {
            System.err.println("Не удалось отправить фото-новость пользователю " + chatId + ": " + e.getMessage());
        }
    }

    private void sendTextMessage(Long chatId, NewsDraft draft) {
        SendMessage message = new SendMessage();
        message.setChatId(chatId.toString());
        message.setText("📢 " + draft.getText());

        InlineKeyboardMarkup markup = createMarkup(draft);
        if (markup != null) {
            message.setReplyMarkup(markup);
        }

        try {
            referralBot.execute(message);
        } catch (TelegramApiException e) {
            System.err.println("Не удалось отправить текстовую новость пользователю " + chatId + ": " + e.getMessage());
        }
    }

    private InlineKeyboardMarkup createMarkup(NewsDraft draft) {
        List<List<InlineKeyboardButton>> keyboard = new ArrayList<>();

        if (draft.hasButton()) {
            InlineKeyboardButton userButton = new InlineKeyboardButton();
            userButton.setText(draft.getButtonText());
            userButton.setUrl(draft.getButtonUrl());
            keyboard.add(List.of(userButton));
        }

        InlineKeyboardButton defaultButton = new InlineKeyboardButton();
        defaultButton.setText(defaultButtonText);
        defaultButton.setUrl(defaultButtonUrl);
        keyboard.add(List.of(defaultButton));

        InlineKeyboardMarkup markup = new InlineKeyboardMarkup();
        markup.setKeyboard(keyboard);
        return markup;
    }
}