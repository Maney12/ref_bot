package com.example.naim_bot.service;

import com.example.naim_bot.entity.ReferralLink;

import java.util.List;

public interface ReferralLinkService {
    List<ReferralLink> getAllActiveLinks();
    List<ReferralLink> getAllLinks();
    ReferralLink saveLink(ReferralLink link);
    ReferralLink getLinkById(Long id);
    void deleteLinkById(Long id);
}