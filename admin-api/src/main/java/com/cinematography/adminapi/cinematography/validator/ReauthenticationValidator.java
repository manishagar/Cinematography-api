package com.cinematography.adminapi.cinematography.validator;

import org.springframework.stereotype.Component;
import org.springframework.validation.Errors;
import org.springframework.validation.Validator;
import com.cinematography.adminapi.cinematography.dtos.*;
import static com.cinematography.adminapi.cinematography.validator.SecurityValidationSupport.*;
@Component
public class ReauthenticationValidator implements Validator {
    @Override public boolean supports(Class<?> type) { return ReauthenticationDetails.class.isAssignableFrom(type); }
    @Override public void validate(Object target, Errors e) {
        if (target == null || !supports(target.getClass())) { e.reject("security.invalidTarget"); return; }
        ReauthenticationDetails d=(ReauthenticationDetails)target;
        require(e,"method",one(d.getMethod(),"PASSWORD","EMAIL_OTP","TOTP"));
        require(e,"action",text(d.getAction(),64));
        String c=d.getCredential();
        require(e,"credential",c!=null && ("PASSWORD".equals(d.getMethod()) ? !c.isEmpty() && c.length()<=1024 : "TOTP".equals(d.getMethod()) ? c.matches("[0-9]{6}") : c.matches("[0-9]{6,8}")));
        if ("EMAIL_OTP".equals(d.getMethod())) require(e,"challengeId",uuid(d.getChallengeId()));
    }
}
