package com.example.naim_bot.entity;

// com/example/naim_bot/entity/ReferralLink.java

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "referral_links")
@Getter
@Setter
public class ReferralLink {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 500) // Увеличим до 500
    private String title;

    @Column(nullable = false, length = 1000) // Увеличим до 1000
    private String url;

    @Column(length = 2000) // Увеличим до 2000
    private String description;

    @Column(length = 1000) // Увеличим до 1000
    private String imageUrl;

    @Column(nullable = false)
    private Boolean isActive = true;
}