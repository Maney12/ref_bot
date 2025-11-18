package com.example.naim_bot.controller;

import com.example.naim_bot.entity.ReferralLink;
import com.example.naim_bot.service.ReferralLinkService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

@Controller
@RequestMapping("/admin")
public class AdminController {

    private final ReferralLinkService referralLinkService;

    public AdminController(ReferralLinkService referralLinkService) {
        this.referralLinkService = referralLinkService;
    }

    @GetMapping
    public String adminPanel(Model model) {
        model.addAttribute("links", referralLinkService.getAllLinks());
        model.addAttribute("newLink", new ReferralLink());
        return "admin"; // admin.html
    }

    @PostMapping("/save")
    public String saveLink(@ModelAttribute ReferralLink link) {
        referralLinkService.saveLink(link);
        return "redirect:/admin";
    }

    @GetMapping("/delete/{id}")
    public String deleteLink(@PathVariable Long id) {
        referralLinkService.deleteLinkById(id);
        return "redirect:/admin";
    }
}