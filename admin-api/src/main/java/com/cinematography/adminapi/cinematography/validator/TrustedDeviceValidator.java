package com.cinematography.adminapi.cinematography.validator;

import org.springframework.stereotype.Component;
import org.springframework.validation.Errors;
import org.springframework.validation.Validator;
import com.cinematography.adminapi.cinematography.dtos.*;
import static com.cinematography.adminapi.cinematography.validator.SecurityValidationSupport.*;
@Component
public class TrustedDeviceValidator implements Validator {
    @Override public boolean supports(Class<?> type) { return TrustedDeviceActionDetails.class.isAssignableFrom(type); }
    @Override public void validate(Object target, Errors e) {
        if (target == null || !supports(target.getClass())) { e.reject("security.invalidTarget"); return; }
        TrustedDeviceActionDetails d=(TrustedDeviceActionDetails)target;
        require(e,"action",one(d.getAction(),"REGISTER","REVOKE","REVOKE_ALL"));
        if ("REGISTER".equals(d.getAction())) require(e,"deviceName",text(d.getDeviceName(),150));
        if ("REVOKE".equals(d.getAction())) require(e,"trustedDeviceId",positive(d.getTrustedDeviceId()));
        if (one(d.getAction(),"REVOKE","REVOKE_ALL")) require(e,"reason",text(d.getReason(),500));
    }
}
