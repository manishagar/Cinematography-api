package com.cinematography.adminapi.cinematography.controller;

import org.springframework.stereotype.Component;

import com.cinematography.adminapi.cinematography.repository.AdminUserRepository;
import com.cinematography.adminapi.cinematography.repository.BannerDetailsRepository;
import com.cinematography.adminapi.cinematography.repository.FileRepository;
import com.cinematography.adminapi.cinematography.repository.FolderRepository;
import com.cinematography.adminapi.cinematography.repository.OtpRateLimitRepository;
import com.cinematography.adminapi.cinematography.repository.UserLoginOtpRepository;

import com.cinematography.adminapi.cinematography.repository.AuthenticationSettingsRepository;
import com.cinematography.adminapi.cinematography.repository.AuthenticationSettingsHistoryRepository;
import com.cinematography.adminapi.cinematography.repository.AuthenticationIpRuleRepository;
import com.cinematography.adminapi.cinematography.repository.UserTrustedDeviceRepository;

import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class AdminRepositoriesBundle {

    public final AdminUserRepository adminUserRepository;
    public final FileRepository fileRepository;
    public final FolderRepository folderRepository;
    public final BannerDetailsRepository bannerDetailsRepository;
    public final UserLoginOtpRepository userLoginOtpRepository;
    public final OtpRateLimitRepository otpRateLimitRepository;

    public final AuthenticationSettingsRepository authenticationSettingsRepository;
    public final AuthenticationSettingsHistoryRepository authenticationSettingsHistoryRepository;
    public final AuthenticationIpRuleRepository authenticationIpRuleRepository;
    public final UserTrustedDeviceRepository userTrustedDeviceRepository;
}
