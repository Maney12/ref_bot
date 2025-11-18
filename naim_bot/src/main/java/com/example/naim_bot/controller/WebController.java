package com.example.naim_bot.controller;

import com.example.naim_bot.service.ReferralLinkService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class WebController {

    private final ReferralLinkService referralLinkService;

    public WebController(ReferralLinkService referralLinkService) {
        this.referralLinkService = referralLinkService;
    }

    @GetMapping("/")
    public String home(Model model) {
        model.addAttribute("links", referralLinkService.getAllActiveLinks());
        return "index"; // index.html
    }
}