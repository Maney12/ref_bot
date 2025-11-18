package com.example.naim_bot.controller;

import com.example.naim_bot.service.NewsService;
import com.example.naim_bot.utils.NewsDraft;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class NewsController {

    private final NewsService newsService;

    public NewsController(NewsService newsService) {
        this.newsService = newsService;
    }

    @PostMapping("/api/news")
    public ResponseEntity<String> receiveNews(@RequestBody NewsDraft newsDraft) {
        System.out.println("Получена новость: " + newsDraft.getText());
        newsService.broadcastNews(newsDraft); // Передаём весь объект
        return ResponseEntity.ok("News received and broadcasted");
    }
}