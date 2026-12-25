package com.cinematography.adminapi.cinematography.validator;

import org.springframework.stereotype.Component;
import org.springframework.validation.Errors;
import org.springframework.validation.Validator;
import com.cinematography.adminapi.cinematography.dtos.*;
import static com.cinematography.adminapi.cinematography.validator.SecurityValidationSupport.*;
@Component
public class TwoFactorAuthenticationValidator implements Validator {
    @Override public boolean supports(Class<?> type) { return TwoFactorVerifyDetails.class.isAssignableFrom(type) || TwoFactorSetupDetails.class.isAssignableFrom(type); }
    @Override public void validate(Object target, Errors e) {
        if (target == null || !supports(target.getClass())) { e.reject("security.invalidTarget"); return; }
        if (target instanceof TwoFactorSetupDetails setup) {
            require(e,"setupChallengeId",uuid(setup.getSetupChallengeId()));
            require(e,"code",setup.getCode()!=null && setup.getCode().matches("[0-9]{6}")); return;
        }
        TwoFactorVerifyDetails d=(TwoFactorVerifyDetails)target;
        require(e,"challengeId",uuid(d.getChallengeId()));
        require(e,"method",one(d.getMethod(),"TOTP","RECOVERY_CODE"));
        require(e,"code",d.getCode()!=null && ("TOTP".equals(d.getMethod()) ? d.getCode().matches("[0-9]{6}") : d.getCode().matches("[A-Za-z0-9-]{12,64}")));
    }
}
