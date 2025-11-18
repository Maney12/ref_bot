package com.example.naim_bot.bots;

import com.example.naim_bot.service.UserService;
import lombok.Getter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.telegram.telegrambots.bots.TelegramLongPollingBot;
import org.telegram.telegrambots.meta.api.methods.send.SendPhoto;
import org.telegram.telegrambots.meta.api.objects.InputFile;
import org.telegram.telegrambots.meta.api.objects.Update;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.InlineKeyboardMarkup;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.buttons.InlineKeyboardButton;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.List;

@Component
@Getter
public class ReferralBot extends TelegramLongPollingBot {

    @Value("${telegram.bot.token}")
    private String botToken;

    private final UserService userService; // ✅ Добавляем UserService

    // Обновленные пути к файлам
    private final String textResourcePath = "static/main_text.txt";
    private final String linkResourcePath = "static/ref_link.txt";
    private final String imagePath = "static/image.png";
    private final String managerTextResourcePath = "static/manager_main.txt";
    private final String managerLinkResourcePath = "static/manager_link.txt";
    private final String managerPhotoResourcePath = "static/manager_photo.png";
    private final String webLinkResourcePath = "static/web_link.txt";

    // Конструктор для внедрения UserService
    public ReferralBot(@Value("${telegram.bot.token}") String botToken, UserService userService) {
        this.botToken = botToken;
        this.userService = userService;
    }

    @Override
    public String getBotUsername() {
        return "your_bot_name"; // Укажи имя бота (его username в Telegram)
    }

    @Override
    public String getBotToken() {
        return botToken; // ✅ Добавляем метод
    }

    @Override
    public void onUpdateReceived(Update update) {
        if (update.hasMessage() && update.getMessage().hasText()) {
            String messageText = update.getMessage().getText();
            var message = update.getMessage(); // Для передачи в UserInit
            Long chatId = message.getChatId();

            if ("/start".equals(messageText)) {
                userService.UserInit(message); // ✅ Регистрируем пользователя
                sendWelcomeMessage(chatId);
                System.out.println(message.getChatId());
            }
            if ("/help".equals(messageText)) {
                sendHelpMessage(chatId);
            }
            if ("other".equals(messageText)) {
                // ...
            }
        }
    }

    private void sendHelpMessage(Long chatId) {
        String text;
        String link;
        String webLink;
        try {
            text = loadResourceFile(managerTextResourcePath);
            link = loadResourceFile(managerLinkResourcePath);
            webLink = loadResourceFile(webLinkResourcePath);
        } catch (Exception e) {
            System.err.println("Ошибка при загрузке ресурсов: " + e.getMessage());
            return;
        }

        SendPhoto photoMessage = new SendPhoto();
        photoMessage.setChatId(chatId.toString());
        photoMessage.setPhoto(getResourceFile(managerPhotoResourcePath));
        photoMessage.setCaption(text);

        InlineKeyboardButton button = new InlineKeyboardButton();
        InlineKeyboardButton button1 = new InlineKeyboardButton();
        button.setText("Написать менеджеру");
        button1.setText("Больше вакансий");
        button.setUrl(link);
        button1.setUrl(webLink);

        InlineKeyboardMarkup markup = new InlineKeyboardMarkup();
        markup.setKeyboard(List.of(List.of(button), List.of(button1)));
        photoMessage.setReplyMarkup(markup);

        try {
            execute(photoMessage);
        } catch (TelegramApiException e) {
            e.printStackTrace();
        }
    }

    private void sendWelcomeMessage(Long chatId) {
        String text;
        String link;
        String webLink; // ✅ Раскомментируем

        try {
            text = loadResourceFile(textResourcePath);
            link = loadResourceFile(linkResourcePath);
            webLink = loadResourceFile(webLinkResourcePath); // ✅ Раскомментируем
        } catch (Exception e) {
            System.err.println("Ошибка при загрузке ресурсов: " + e.getMessage());
            return;
        }

        SendPhoto photoMessage = new SendPhoto();
        photoMessage.setChatId(chatId.toString());
        photoMessage.setPhoto(getResourceFile(imagePath));
        photoMessage.setCaption(text);

        InlineKeyboardButton button = new InlineKeyboardButton();
        InlineKeyboardButton button1 = new InlineKeyboardButton(); // ✅ Раскомментируем

        button.setText("Вперед зарабатывать");
        button1.setText("Больше вакансий"); // ✅ Раскомментируем

        button.setUrl(link);
        button1.setUrl(webLink); // ✅ Раскомментируем

        InlineKeyboardMarkup markup = new InlineKeyboardMarkup();
        // Добавляем обе кнопки в один ряд:
        markup.setKeyboard(List.of(List.of(button), List.of(button1))); //
        photoMessage.setReplyMarkup(markup);

        try {
            execute(photoMessage);
        } catch (TelegramApiException e) {
            e.printStackTrace();
        }
    }

    private String loadResourceFile(String resourcePath) {
        try (InputStream is = getClass().getClassLoader().getResourceAsStream(resourcePath);
             BufferedReader reader = new BufferedReader(new InputStreamReader(is))) {
            if (is == null) {
                throw new IOException("Resource not found: " + resourcePath);
            }
            return reader.lines().reduce("", (a, b) -> a + "\n" + b).trim();
        } catch (IOException e) {
            throw new RuntimeException("Could not read resource file: " + resourcePath, e);
        }
    }

    private InputFile getResourceFile(String resourcePath) {
        InputStream is = getClass().getClassLoader().getResourceAsStream(resourcePath);
        if (is == null) {
            throw new RuntimeException("Resource not found: " + resourcePath);
        }
        return new InputFile(is, "image.png");
    }
}