package com.cinematography.adminapi.cinematography.dtos;

import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;
import java.time.LocalDateTime;
import java.util.List;
import com.fasterxml.jackson.annotation.JsonProperty;

@Getter
@Setter
@NoArgsConstructor
public class PasswordPolicyDetails {
    private Integer passwordMinLength;
    private Integer passwordMaxLength;
    private Boolean passwordUppercaseRequired;
    private Boolean passwordLowercaseRequired;
    private Boolean passwordNumericRequired;
    private Boolean passwordSpecialCharRequired;
    private Boolean passwordSpacesAllowed;
    private Boolean passwordExpiryEnabled;
    private Integer passwordExpiryDays;
    private Integer passwordFirstReminderDays;
    private Integer passwordSecondReminderDays;
    private Integer passwordHistoryCount;
    private Boolean compromisedPasswordCheckEnabled;
}
