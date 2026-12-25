package com.cinematography.adminapi.cinematography.validator;

import com.cinematography.adminapi.cinematography.dtos.*;
import org.springframework.stereotype.Component;
import org.springframework.validation.Errors;
import org.springframework.validation.Validator;

@Component
public class AuthenticationSettingsRestoreValidator implements Validator {
    @Override public boolean supports(Class<?> type) { return AuthenticationSettingsRestoreDetails.class.isAssignableFrom(type); }
    @Override public void validate(Object target, Errors e) {
        AuthenticationSettingsRestoreDetails d = (AuthenticationSettingsRestoreDetails) target;
        if (d.getExpectedVersion() == null || d.getExpectedVersion() < 0) e.rejectValue("expectedVersion", "version.invalid", "Nonnegative version required");
        if (d.getRestoreVersion() == null || d.getRestoreVersion() < 0 || (d.getExpectedVersion() != null && d.getRestoreVersion() >= d.getExpectedVersion())) e.rejectValue("restoreVersion", "version.invalid", "Earlier version required");
        AuthenticationSettingsValidator.reason(e, d.getChangeReason());
    }
}
