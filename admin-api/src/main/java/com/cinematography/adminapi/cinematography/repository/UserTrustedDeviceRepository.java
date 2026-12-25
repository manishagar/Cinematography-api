package com.cinematography.adminapi.cinematography.repository;

import com.cinematography.adminapi.cinematography.entities.UserTrustedDeviceValue;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.*;
import java.util.*;
import java.time.LocalDateTime;

public interface UserTrustedDeviceRepository extends JpaRepository<UserTrustedDeviceValue, Long> {
    List<UserTrustedDeviceValue> findByUserIdAndRevokedAtIsNullAndTrustExpiresAtAfter(Long userId, LocalDateTime now);
    Optional<UserTrustedDeviceValue> findByTrustTokenHash(String trustTokenHash);
}
