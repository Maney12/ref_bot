package com.example.naim_bot.service.impl;

// com/example/naim_bot/service/impl/ReferralLinkServiceImpl.java

import com.example.naim_bot.entity.ReferralLink;
import com.example.naim_bot.repository.ReferralLinkRepository;
import com.example.naim_bot.service.ReferralLinkService;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@AllArgsConstructor
public class ReferralLinkServiceImpl implements ReferralLinkService {

    private final ReferralLinkRepository repository;

    @Override
    public List<ReferralLink> getAllActiveLinks() {
        return repository.findByIsActiveTrue();
    }

    @Override
    public List<ReferralLink> getAllLinks() {
        return repository.findAll();
    }

    @Override
    public ReferralLink saveLink(ReferralLink link) {
        return repository.save(link);
    }

    @Override
    public ReferralLink getLinkById(Long id) {
        return repository.findById(id).orElse(null);
    }

    @Override
    public void deleteLinkById(Long id) {
        repository.deleteById(id);
    }
}