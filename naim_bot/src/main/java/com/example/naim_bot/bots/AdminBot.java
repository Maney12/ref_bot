package com.example.naim_bot.bots;

import com.example.naim_bot.enums.AdminState;
import com.example.naim_bot.service.NewsService;
import com.example.naim_bot.utils.NewsDraft;
import lombok.Getter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.telegram.telegrambots.bots.TelegramLongPollingBot;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.methods.send.SendPhoto;
import org.telegram.telegrambots.meta.api.objects.CallbackQuery;
import org.telegram.telegrambots.meta.api.objects.Message;
import org.telegram.telegrambots.meta.api.objects.Update;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.InlineKeyboardMarkup;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.buttons.InlineKeyboardButton;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Component
@Getter
public class AdminBot extends TelegramLongPollingBot {

    @Value("${admin.bot.token}")
    private String botToken;

    @Value("${main.bot.api.url}")
    private String mainBotApiUrl;

    @Value("${admin.chat.id}")
    private Long adminChatId;

    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .build();

    // Храним состояние и черновик для каждого чата (в реальности лучше в БД)
    private final Map<Long, AdminState> userStates = new HashMap<>();
    private final Map<Long, NewsDraft> newsDrafts = new HashMap<>();
    // В классе AdminBot добавь:
    private final NewsService newsService;

    // Конструктор для Spring
    public AdminBot(@Value("${admin.bot.token}") String botToken,
                    @Value("${main.bot.api.url}") String mainBotApiUrl,
                    @Value("${admin.chat.id}") Long adminChatId,
                    NewsService newsService) {
        this.botToken = botToken;
        this.mainBotApiUrl = mainBotApiUrl;
        this.adminChatId = adminChatId;
        this.newsService = newsService; // ✅ Внедряем сервис
    }

    @Override
    public String getBotUsername() {
        return "your_admin_bot_name";
    }

    @Override
    public String getBotToken() {
        return botToken;
    }

    @Override
    public void onUpdateReceived(Update update) {
        if (update.hasMessage() && update.getMessage().hasText()) {
            Long chatId = update.getMessage().getChatId();
            String text = update.getMessage().getText();

            // Проверяем, что сообщение от админа
            if (!chatId.equals(adminChatId)) {
                sendUnauthorizedMessage(chatId);
                return;
            }

            // Обрабатываем команду /new_news
            if ("/new_news".equals(text)) {
                startNewsCreation(chatId);
                return;
            }

            // Обрабатываем текущее состояние админа
            AdminState state = userStates.getOrDefault(chatId, AdminState.IDLE);

            switch (state) {
                case WAITING_FOR_NEWS_TEXT -> handleNewsText(chatId, text);
                case WAITING_FOR_NEWS_PHOTO -> handleNewsPhoto(chatId, update.getMessage());
                case WAITING_FOR_BUTTON_CHOICE -> handleButtonChoice(chatId, text);
                case WAITING_FOR_BUTTON_TEXT -> handleButtonText(chatId, text);
                case WAITING_FOR_BUTTON_URL -> handleButtonUrl(chatId, text);
                case CONFIRMING_NEWS -> handleConfirmation(chatId, text);
                default -> sendIdleMessage(chatId);
            }
        } else if (update.hasMessage() && update.getMessage().hasPhoto()) {
            Long chatId = update.getMessage().getChatId();
            if (!chatId.equals(adminChatId)) {
                sendUnauthorizedMessage(chatId);
                return;
            }
            AdminState state = userStates.getOrDefault(chatId, AdminState.IDLE);
            if (state == AdminState.WAITING_FOR_NEWS_PHOTO) {
                handleNewsPhoto(chatId, update.getMessage());
            }
        } else if (update.hasCallbackQuery()) { // Обработка нажатий на кнопки
            handleCallbackQuery(update.getCallbackQuery());
        }
    }

    private void startNewsCreation(Long chatId) {
        userStates.put(chatId, AdminState.WAITING_FOR_NEWS_TEXT);
        newsDrafts.put(chatId, new NewsDraft()); // Создаём новый черновик

        SendMessage message = new SendMessage();
        message.setChatId(chatId.toString());
        message.setText("📝 Добавьте текст новости:");
        try {
            execute(message);
        } catch (TelegramApiException e) {
            e.printStackTrace();
        }
    }

    private void handleNewsText(Long chatId, String text) {
        NewsDraft draft = newsDrafts.get(chatId);
        draft.setText(text);

        userStates.put(chatId, AdminState.WAITING_FOR_NEWS_PHOTO);

        SendMessage message = new SendMessage();
        message.setChatId(chatId.toString());
        message.setText("🖼️ Добавьте фото (по желанию) или напишите 'Пропустить':");

        try {
            execute(message);
        } catch (TelegramApiException e) {
            e.printStackTrace();
        }
    }

    private void handleNewsPhoto(Long chatId, Message message) {
        if (message.hasPhoto()) {
            String fileId = message.getPhoto().get(message.getPhoto().size() - 1).getFileId();

            try {
                org.telegram.telegrambots.meta.api.methods.GetFile getFileMethod = new org.telegram.telegrambots.meta.api.methods.GetFile();
                getFileMethod.setFileId(fileId);

                org.telegram.telegrambots.meta.api.objects.File file = execute(getFileMethod);
                String filePath = file.getFilePath();

                HttpRequest downloadRequest = HttpRequest.newBuilder()
                        .uri(URI.create("https://api.telegram.org/file/bot" + botToken + "/" + filePath))
                        .GET()
                        .build();

                HttpResponse<InputStream> downloadResponse = httpClient.send(downloadRequest, HttpResponse.BodyHandlers.ofInputStream());

                if (downloadResponse.statusCode() == 200) {
                    try (InputStream inputStream = downloadResponse.body();
                         ByteArrayOutputStream buffer = new ByteArrayOutputStream()) {

                        int nRead;
                        byte[] data = new byte[1024];
                        while ((nRead = inputStream.read(data, 0, data.length)) != -1) {
                            buffer.write(data, 0, nRead);
                        }
                        byte[] imageData = buffer.toByteArray();

                        // Сохраняем byte[] в NewsDraft, а не InputFile
                        NewsDraft draft = newsDrafts.get(chatId);
                        draft.setPhotoData(imageData);
                    }
                } else {
                    SendMessage error = new SendMessage();
                    error.setChatId(chatId.toString());
                    error.setText("❌ Не удалось скачать фото. Попробуйте ещё раз.");
                    try {
                        execute(error);
                    } catch (TelegramApiException ex) {
                        ex.printStackTrace();
                    }
                    return;
                }

            } catch (TelegramApiException | IOException | InterruptedException e) {
                e.printStackTrace();
                SendMessage error = new SendMessage();
                error.setChatId(chatId.toString());
                error.setText("❌ Не удалось получить фото. Попробуйте ещё раз.");
                try {
                    execute(error);
                } catch (TelegramApiException ex) {
                    ex.printStackTrace();
                }
                Thread.currentThread().interrupt();
                return;
            }

        }

        userStates.put(chatId, AdminState.WAITING_FOR_BUTTON_CHOICE);

        SendMessage messageToSend = new SendMessage();
        messageToSend.setChatId(chatId.toString());
        messageToSend.setText("🔗 Добавить кнопку? (Да / Нет):");

        try {
            execute(messageToSend);
        } catch (TelegramApiException e) {
            e.printStackTrace();
        }
    }

    private void handleButtonChoice(Long chatId, String text) {
        userStates.put(chatId, AdminState.WAITING_FOR_BUTTON_TEXT);

        if ("Да".equalsIgnoreCase(text) || "Yes".equalsIgnoreCase(text)) {
            SendMessage message = new SendMessage();
            message.setChatId(chatId.toString());
            message.setText("✏️ Введите текст кнопки:");
            try {
                execute(message);
            } catch (TelegramApiException e) {
                e.printStackTrace();
            }
        } else {
            // Кнопка не нужна
            NewsDraft draft = newsDrafts.get(chatId);
            draft.setButtonText(null);
            draft.setButtonUrl(null);

            showPreviewAndConfirm(chatId);
        }
    }

    private void handleButtonText(Long chatId, String text) {
        NewsDraft draft = newsDrafts.get(chatId);
        draft.setButtonText(text);

        userStates.put(chatId, AdminState.WAITING_FOR_BUTTON_URL);

        SendMessage message = new SendMessage();
        message.setChatId(chatId.toString());
        message.setText("🔗 Введите ссылку для кнопки:");
        try {
            execute(message);
        } catch (TelegramApiException e) {
            e.printStackTrace();
        }
    }

    private void handleButtonUrl(Long chatId, String text) {
        // Валидация URL (упрощённо)
        if (!text.startsWith("http://") && !text.startsWith("https://")) {
            SendMessage message = new SendMessage();
            message.setChatId(chatId.toString());
            message.setText("❌ Некорректная ссылка. Пожалуйста, введите полный URL (например, https://example.com):");
            try {
                execute(message);
            } catch (TelegramApiException e) {
                e.printStackTrace();
            }
            return;
        }

        NewsDraft draft = newsDrafts.get(chatId);
        draft.setButtonUrl(text);

        showPreviewAndConfirm(chatId);
    }

    private void showPreviewAndConfirm(Long chatId) {
        userStates.put(chatId, AdminState.CONFIRMING_NEWS);

        NewsDraft draft = newsDrafts.get(chatId);

        if (draft.getPhotoData() != null) {
            SendPhoto photoMessage = new SendPhoto();
            photoMessage.setChatId(chatId.toString());
            // Создаём InputStream из byte[] в момент отправки
            photoMessage.setPhoto(new org.telegram.telegrambots.meta.api.objects.InputFile(
                    new ByteArrayInputStream(draft.getPhotoData()), "photo.jpg"
            ));
            photoMessage.setCaption("📢 Вот как будет выглядеть новость:\n\n" + draft.getText());

            InlineKeyboardMarkup markup = new InlineKeyboardMarkup();
            InlineKeyboardButton confirmButton = new InlineKeyboardButton();
            confirmButton.setText("✅ Опубликовать");
            confirmButton.setCallbackData("publish_news");

            InlineKeyboardButton cancelButton = new InlineKeyboardButton();
            cancelButton.setText("❌ Отмена");
            cancelButton.setCallbackData("cancel_news");

            markup.setKeyboard(List.of(List.of(confirmButton, cancelButton)));
            photoMessage.setReplyMarkup(markup);

            try {
                execute(photoMessage);
            } catch (TelegramApiException e) {
                e.printStackTrace();
            }
        } else {
            // Если фото нет, просто отправляем текст с кнопками
            SendMessage message = new SendMessage();
            message.setChatId(chatId.toString());
            message.setText("📢 Вот как будет выглядеть новость:\n\n" + draft.getText());

            InlineKeyboardMarkup markup = new InlineKeyboardMarkup();
            InlineKeyboardButton confirmButton = new InlineKeyboardButton();
            confirmButton.setText("✅ Опубликовать");
            confirmButton.setCallbackData("publish_news");

            InlineKeyboardButton cancelButton = new InlineKeyboardButton();
            cancelButton.setText("❌ Отмена");
            cancelButton.setCallbackData("cancel_news");

            markup.setKeyboard(List.of(List.of(confirmButton, cancelButton)));
            message.setReplyMarkup(markup);

            try {
                execute(message);
            } catch (TelegramApiException e) {
                e.printStackTrace();
            }
        }
    }

    private void handleConfirmation(Long chatId, String text) {
        if ("Да".equalsIgnoreCase(text) || "Опубликовать".equalsIgnoreCase(text)) {
            publishNews(chatId);
        } else {
            cancelNews(chatId);
        }
    }

    private void handleCallbackQuery(CallbackQuery callbackQuery) {
        Long chatId = callbackQuery.getMessage().getChatId();
        String data = callbackQuery.getData(); // "publish_news" или "cancel_news"

        if ("publish_news".equals(data)) {
            publishNews(chatId);
        } else if ("cancel_news".equals(data)) {
            cancelNews(chatId);
        }

        // Отправляем ответ, чтобы убрать "крутилку"
        try {
            answerCallbackQuery(callbackQuery.getId(), "✅ Действие выполнено");
        } catch (TelegramApiException e) {
            e.printStackTrace();
        }
    }

    private void answerCallbackQuery(String callbackQueryId, String text) throws TelegramApiException {
        org.telegram.telegrambots.meta.api.methods.AnswerCallbackQuery answerCallbackQuery = new org.telegram.telegrambots.meta.api.methods.AnswerCallbackQuery();
        answerCallbackQuery.setCallbackQueryId(callbackQueryId);
        answerCallbackQuery.setText(text);
        answerCallbackQuery.setShowAlert(false); // false — без всплывающего окна

        execute(answerCallbackQuery);
    }

    private void publishNews(Long chatId) {
        NewsDraft draft = newsDrafts.get(chatId);

        // Вызываем сервис напрямую — без HTTP!
        newsService.broadcastNews(draft);

        try {
            SendMessage message = new SendMessage();
            message.setChatId(chatId.toString());
            message.setText("✅ Новость успешно опубликована всем подписчикам!");
            execute(message);
        } catch (TelegramApiException e) {
            e.printStackTrace();
        }

        // Сброс состояния
        userStates.put(chatId, AdminState.IDLE);
        newsDrafts.remove(chatId);
    }

    private void cancelNews(Long chatId) {
        try {
            SendMessage message = new SendMessage();
            message.setChatId(chatId.toString());
            message.setText("❌ Публикация отменена.");
            execute(message);
        } catch (TelegramApiException e) {
            e.printStackTrace();
        }

        // Сброс состояния
        userStates.put(chatId, AdminState.IDLE);
        newsDrafts.remove(chatId);
    }

    private void sendIdleMessage(Long chatId) {
        SendMessage message = new SendMessage();
        message.setChatId(chatId.toString());
        message.setText("🤖 Используйте команду /new_news для создания новости.");
        try {
            execute(message);
        } catch (TelegramApiException e) {
            e.printStackTrace();
        }
    }

    private void sendUnauthorizedMessage(Long chatId) {
        SendMessage message = new SendMessage();
        message.setChatId(chatId.toString());
        message.setText("❌ У вас нет доступа к этому боту.");
        try {
            execute(message);
        } catch (TelegramApiException e) {
            e.printStackTrace();
        }
    }
}