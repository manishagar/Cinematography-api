package com.cinematography.adminapi.cinematography.controller;

import org.springframework.stereotype.Component;

import com.cinematography.adminapi.cinematography.utilities.BannerDetailsUtility;

import lombok.RequiredArgsConstructor;

@Component 
@RequiredArgsConstructor 
public  class AdminUtilitiesBundle {

    public final BannerDetailsUtility bannerDetailsUtility;

    
}