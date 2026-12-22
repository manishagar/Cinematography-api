package com.cinematography.adminapi.cinematography.validator;

import org.springframework.stereotype.Component;
import org.springframework.validation.Errors;
import org.springframework.validation.Validator;
import com.cinematography.adminapi.cinematography.dtos.*;
import static com.cinematography.adminapi.cinematography.validator.SecurityValidationSupport.*;
@Component
public class PasswordPolicyValidator implements Validator {
    @Override public boolean supports(Class<?> type) { return PasswordPolicyValidationDetails.class.isAssignableFrom(type); }
    @Override public void validate(Object target, Errors e) {
        if (target == null || !supports(target.getClass())) { e.reject("security.invalidTarget"); return; }
        PasswordPolicyValidationDetails d=(PasswordPolicyValidationDetails)target;
        var p = d.getPolicy(); String s = d.getPassword();
        if (p == null || !range(p.getPasswordMinLength(),15,64) || !range(p.getPasswordMaxLength(),64,256) || p.getPasswordMinLength()>p.getPasswordMaxLength() || p.getPasswordSpacesAllowed()==null || p.getPasswordUppercaseRequired()==null || p.getPasswordLowercaseRequired()==null || p.getPasswordNumericRequired()==null || p.getPasswordSpecialCharRequired()==null) { require(e,"policy",false); return; }
        if (s == null || s.length()>512) { require(e,"password",false); return; }
        int n=s.codePointCount(0,s.length());
        require(e,"password",n>=p.getPasswordMinLength() && n<=p.getPasswordMaxLength() && !s.isBlank() && s.codePoints().noneMatch(Character::isISOControl) && (p.getPasswordSpacesAllowed() || s.codePoints().noneMatch(c->Character.isWhitespace(c)||Character.isSpaceChar(c))) && (!p.getPasswordUppercaseRequired() || s.codePoints().anyMatch(Character::isUpperCase)) && (!p.getPasswordLowercaseRequired() || s.codePoints().anyMatch(Character::isLowerCase)) && (!p.getPasswordNumericRequired() || s.codePoints().anyMatch(Character::isDigit)) && (!p.getPasswordSpecialCharRequired() || s.codePoints().anyMatch(c->!Character.isLetterOrDigit(c)&&!Character.isWhitespace(c)&&!Character.isSpaceChar(c))));
    }
}
