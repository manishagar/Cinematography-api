package com.cinematography.adminapi.cinematography.service;
import org.springframework.stereotype.Service;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import com.cinematography.adminapi.cinematography.dtos.*;
import com.cinematography.adminapi.cinematography.validator.PasswordPolicyValidator;
import lombok.RequiredArgsConstructor;
@Service @RequiredArgsConstructor
public class PasswordPolicyService {
 private final AuthenticationPolicyService policies;
 private final PasswordPolicyValidator validator;
 public boolean valid(String password) {
  var s=policies.current(); var p=new PasswordPolicyDetails();
  p.setPasswordMinLength(s.getPasswordMinLength());
  p.setPasswordMaxLength(s.getPasswordMaxLength());
  p.setPasswordSpacesAllowed(s.getPasswordSpacesAllowed());
  p.setPasswordUppercaseRequired(s.getPasswordUppercaseRequired());
  p.setPasswordLowercaseRequired(s.getPasswordLowercaseRequired());
  p.setPasswordNumericRequired(s.getPasswordNumericRequired());
  p.setPasswordSpecialCharRequired(s.getPasswordSpecialCharRequired());
  var d=new PasswordPolicyValidationDetails(); d.setPassword(password); d.setPolicy(p);
  var errors=new BeanPropertyBindingResult(d,"passwordPolicy"); validator.validate(d,errors);
  return !errors.hasErrors();
 }
 public record ExpiryPolicy(boolean enabled, int days, int firstReminder, int secondReminder) {}
 public ExpiryPolicy expiryPolicy(){
  var s=policies.current();
  var enabled=s.getPasswordExpiryEnabled(); var days=s.getPasswordExpiryDays();
  var first=s.getPasswordFirstReminderDays(); var second=s.getPasswordSecondReminderDays();
  if(enabled==null||days==null||first==null||second==null||days<30||days>365||second<1||first<=second||first>days)
   throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,"Password expiry policy unavailable");
  return new ExpiryPolicy(enabled,days,first,second);
 }
 public int historyCount(){var n=policies.current().getPasswordHistoryCount();if(n==null||n<1||n>24)throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,"Password policy unavailable");return n;}
}
