package com.cinematography.adminapi.cinematography.validator;

import org.springframework.stereotype.Component;
import org.springframework.validation.Errors;
import org.springframework.validation.Validator;
import com.cinematography.adminapi.cinematography.dtos.*;
import static com.cinematography.adminapi.cinematography.validator.SecurityValidationSupport.*;
@Component
public class AuthenticationIpRuleValidator implements Validator {
    @Override public boolean supports(Class<?> type) { return AuthenticationIpRuleUpdateDetails.class.isAssignableFrom(type); }
    @Override public void validate(Object target, Errors e) {
        if (target == null || !supports(target.getClass())) { e.reject("security.invalidTarget"); return; }
        AuthenticationIpRuleUpdateDetails d=(AuthenticationIpRuleUpdateDetails)target;
        require(e,"ruleName",text(d.getRuleName(),100));
        require(e,"ruleType",one(d.getRuleType(),"ALLOW","BLOCK"));
        byte[] address=ip(d.getIpAddress());
        require(e,"ipAddress",address!=null);
        require(e,"prefixLength",network(address,d.getPrefixLength()));
        require(e,"priority",range(d.getPriority(),1,10000));
        require(e,"active",d.getActive()!=null);
        require(e,"changeReason",text(d.getChangeReason(),500));
        require(e,"description",optional(d.getDescription(),500));
        require(e,"endsAt",d.getStartsAt()==null || d.getEndsAt()==null || d.getEndsAt().isAfter(d.getStartsAt()));
        require(e,"expectedVersion",d.getRuleId()==null ? d.getExpectedVersion()==null : positive(d.getRuleId()) && d.getExpectedVersion()!=null && d.getExpectedVersion()>=0);
    }
}
