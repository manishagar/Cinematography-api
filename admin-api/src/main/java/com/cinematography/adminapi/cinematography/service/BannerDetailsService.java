package com.cinematography.adminapi.cinematography.service;

import org.jspecify.annotations.NonNull;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.cinematography.adminapi.cinematography.controller.AdminRepositoriesBundle;
import com.cinematography.adminapi.cinematography.entities.BannerValue;

import io.micrometer.observation.annotation.Observed;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@Slf4j
@RequiredArgsConstructor
public class BannerDetailsService {

    public final AdminRepositoriesBundle adminRepositoriesBundle;
    
    @Observed 
    @Transactional 
    public BannerValue registerBanner(@NonNull BannerValue bannerValue) {
        return adminRepositoriesBundle.bannerDetailsRepository.save(bannerValue);
    }

}