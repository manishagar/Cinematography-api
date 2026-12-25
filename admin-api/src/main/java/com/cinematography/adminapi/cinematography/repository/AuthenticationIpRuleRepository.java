package com.cinematography.adminapi.cinematography.repository;

import com.cinematography.adminapi.cinematography.entities.AuthenticationIpRuleValue;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.*;
import java.util.*;
import java.time.LocalDateTime;

public interface AuthenticationIpRuleRepository extends JpaRepository<AuthenticationIpRuleValue, Long> {
    List<AuthenticationIpRuleValue> findBySettingsIdAndActiveTrueOrderByPriorityAscRuleIdAsc(Long settingsId);
}
