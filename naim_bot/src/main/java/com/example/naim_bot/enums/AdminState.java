package com.example.naim_bot.enums;

public enum AdminState {
    IDLE, // Начальное состояние
    WAITING_FOR_NEWS_TEXT,
    WAITING_FOR_NEWS_PHOTO,
    WAITING_FOR_BUTTON_CHOICE,
    WAITING_FOR_BUTTON_TEXT,
    WAITING_FOR_BUTTON_URL,
    CONFIRMING_NEWS
}