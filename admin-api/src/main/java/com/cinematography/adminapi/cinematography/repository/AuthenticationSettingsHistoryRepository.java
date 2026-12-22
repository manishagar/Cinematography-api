package com.cinematography.adminapi.cinematography.repository;

import com.cinematography.adminapi.cinematography.entities.AuthenticationSettingsHistoryValue;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.*;
import java.util.*;
import java.time.LocalDateTime;

public interface AuthenticationSettingsHistoryRepository extends JpaRepository<AuthenticationSettingsHistoryValue, Long> {
    Optional<AuthenticationSettingsHistoryValue> findBySettingsIdAndNewVersion(Long settingsId, Long newVersion);
    Page<AuthenticationSettingsHistoryValue> findBySettingsIdOrderByNewVersionDesc(Long settingsId, Pageable pageable);
}
