package com.example.naim_bot.repository;

import com.example.naim_bot.entity.ReferralLink;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ReferralLinkRepository extends JpaRepository<ReferralLink, Long> {
    List<ReferralLink> findByIsActiveTrue(); // Только активные
}