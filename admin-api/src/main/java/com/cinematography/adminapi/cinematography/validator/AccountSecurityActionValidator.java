package com.cinematography.adminapi.cinematography.validator;

import org.springframework.stereotype.Component;
import org.springframework.validation.Errors;
import org.springframework.validation.Validator;
import com.cinematography.adminapi.cinematography.dtos.*;
import static com.cinematography.adminapi.cinematography.validator.SecurityValidationSupport.*;
@Component
public class AccountSecurityActionValidator implements Validator {
    @Override public boolean supports(Class<?> type) { return AccountSecurityActionDetails.class.isAssignableFrom(type); }
    @Override public void validate(Object target, Errors e) {
        if (target == null || !supports(target.getClass())) { e.reject("security.invalidTarget"); return; }
        AccountSecurityActionDetails d=(AccountSecurityActionDetails)target;
        require(e,"userId",positive(d.getUserId()));
        require(e,"action",one(d.getAction(),"LOCK","UNLOCK","FORCE_PASSWORD_CHANGE","RESET_FAILED_ATTEMPTS","REVOKE_SESSIONS"));
        require(e,"reason",text(d.getReason(),500));
    }
}
