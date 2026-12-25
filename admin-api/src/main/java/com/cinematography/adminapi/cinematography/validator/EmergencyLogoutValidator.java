package com.cinematography.adminapi.cinematography.validator;

import org.springframework.stereotype.Component;
import org.springframework.validation.Errors;
import org.springframework.validation.Validator;
import com.cinematography.adminapi.cinematography.dtos.*;
import static com.cinematography.adminapi.cinematography.validator.SecurityValidationSupport.*;
@Component
public class EmergencyLogoutValidator implements Validator {
    @Override public boolean supports(Class<?> type) { return EmergencyLogoutDetails.class.isAssignableFrom(type); }
    @Override public void validate(Object target, Errors e) {
        if (target == null || !supports(target.getClass())) { e.reject("security.invalidTarget"); return; }
        EmergencyLogoutDetails d=(EmergencyLogoutDetails)target;
        require(e,"scope",one(d.getScope(),"ALL","USER"));
        require(e,"userId","USER".equals(d.getScope()) ? positive(d.getUserId()) : d.getUserId()==null);
        require(e,"reason",text(d.getReason(),500));
        require(e,"confirmation","REVOKE".equals(d.getConfirmation()));
        require(e,"previewId",uuid(d.getPreviewId()));
    }
}
