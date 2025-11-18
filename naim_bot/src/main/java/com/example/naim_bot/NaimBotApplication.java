package com.example.naim_bot;

import com.example.naim_bot.bots.AdminBot;
import com.example.naim_bot.bots.ReferralBot;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.telegram.telegrambots.meta.TelegramBotsApi;
import org.telegram.telegrambots.updatesreceivers.DefaultBotSession;

@SpringBootApplication
public class NaimBotApplication implements CommandLineRunner {

    @Autowired
    private ReferralBot referralBot;

    @Autowired
    private AdminBot adminBot; // ✅ Добавляем админ-бота

    public static void main(String[] args) {
        SpringApplication.run(NaimBotApplication.class, args);
    }

    @Override
    public void run(String... args) throws Exception {
        TelegramBotsApi botsApi = new TelegramBotsApi(DefaultBotSession.class);
        botsApi.registerBot(referralBot); // Основной бот
        botsApi.registerBot(adminBot);    // Админ-бот
    }
}