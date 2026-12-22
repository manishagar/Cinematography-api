package com.cinematography.adminapi.cinematography.controller;

import org.springframework.stereotype.Component;

import com.cinematography.adminapi.cinematography.service.AccountSecurityService;
import com.cinematography.adminapi.cinematography.service.AdminService;
import com.cinematography.adminapi.cinematography.service.BannerDetailsService;
import com.cinematography.adminapi.cinematography.service.EmailAccountService;
import com.cinematography.adminapi.cinematography.service.EmailService;
import com.cinematography.adminapi.cinematography.service.FileManagementService;
import com.cinematography.adminapi.cinematography.service.OtpAuthenticationService;
import com.cinematography.cust.service.JwtService;

import com.cinematography.adminapi.cinematography.service.AuthenticationSettingsService;
import com.cinematography.adminapi.cinematography.service.AuthenticationPolicyService;
import com.cinematography.adminapi.cinematography.service.AuthenticationSettingsCacheService;
import com.cinematography.adminapi.cinematography.service.AuthenticationSettingsHistoryService;
import com.cinematography.adminapi.cinematography.service.AuthenticationPolicyImpactService;
import lombok.RequiredArgsConstructor;

import com.cinematography.adminapi.cinematography.service.OtpRateLimitService;
import com.cinematography.adminapi.cinematography.service.PasswordLoginService;
import com.cinematography.adminapi.cinematography.service.PasswordRecoveryService;
import com.cinematography.adminapi.cinematography.service.SessionAuthenticationService;

@Component
@RequiredArgsConstructor
public class AdminServiceBundle {

    public final AdminService adminService;

    public final JwtService jwtService;

    public final EmailService emailService;

    public final FileManagementService fileManagementService;

    public final BannerDetailsService bannerDetailsService;

    public final OtpAuthenticationService otpAuthenticationService;

    public final OtpRateLimitService otpRateLimitService;
    public final SessionAuthenticationService sessions;

    public final PasswordLoginService passwordLogin;
    public final PasswordRecoveryService passwordRecoveryService;
    public final AccountSecurityService accountSecurityService;
    public final EmailAccountService service;

    public final AuthenticationSettingsService authenticationSettingsService;
    public final AuthenticationPolicyService authenticationPolicyService;
    public final AuthenticationSettingsCacheService authenticationSettingsCacheService;
    public final AuthenticationSettingsHistoryService authenticationSettingsHistoryService;
    public final AuthenticationPolicyImpactService authenticationPolicyImpactService;
}
