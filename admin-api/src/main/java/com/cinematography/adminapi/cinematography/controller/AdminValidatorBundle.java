package com.cinematography.adminapi.cinematography.controller;

import org.springframework.stereotype.Component;

import com.cinematography.adminapi.cinematography.validator.BannerDetailsValidator;
import com.cinematography.adminapi.cinematography.validator.ChangePasswordValidator;
import com.cinematography.adminapi.cinematography.validator.ExpiredPasswordValidator;
import com.cinematography.adminapi.cinematography.validator.FolderDetailsValidator;
import com.cinematography.adminapi.cinematography.validator.ResendOtpValidator;
import com.cinematography.adminapi.cinematography.validator.SendOtpValidator;
import com.cinematography.adminapi.cinematography.validator.VerifyOtpValidator;

import com.cinematography.adminapi.cinematography.validator.AuthenticationSettingsValidator;
import com.cinematography.adminapi.cinematography.validator.AuthenticationSettingsRestoreValidator;

import com.cinematography.adminapi.cinematography.validator.PasswordPolicyValidator;
import com.cinematography.adminapi.cinematography.validator.AccountSecurityActionValidator;
import com.cinematography.adminapi.cinematography.validator.TrustedDeviceValidator;
import com.cinematography.adminapi.cinematography.validator.TwoFactorAuthenticationValidator;
import com.cinematography.adminapi.cinematography.validator.AuthenticationIpRuleValidator;
import com.cinematography.adminapi.cinematography.validator.ReauthenticationValidator;
import com.cinematography.adminapi.cinematography.validator.EmergencyLogoutValidator;
import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class AdminValidatorBundle {

    public final BannerDetailsValidator bannerDetailsValidator;

    public final ChangePasswordValidator changePasswordValidator;

    public final ExpiredPasswordValidator expiredPasswordValidator;

    public final FolderDetailsValidator foldersValidator;

    public final SendOtpValidator sendOtpValidator;

    public final VerifyOtpValidator verifyOtpValidator;

    public final ResendOtpValidator resendOtpValidator;

    public final AuthenticationSettingsValidator authenticationSettingsValidator;
    public final AuthenticationSettingsRestoreValidator authenticationSettingsRestoreValidator;
    public final PasswordPolicyValidator passwordPolicyValidator;
    public final AccountSecurityActionValidator accountSecurityActionValidator;
    public final TrustedDeviceValidator trustedDeviceValidator;
    public final TwoFactorAuthenticationValidator twoFactorAuthenticationValidator;
    public final AuthenticationIpRuleValidator authenticationIpRuleValidator;
    public final ReauthenticationValidator reauthenticationValidator;
    public final EmergencyLogoutValidator emergencyLogoutValidator;
}
