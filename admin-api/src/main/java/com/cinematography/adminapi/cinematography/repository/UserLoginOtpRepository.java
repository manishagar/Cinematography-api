package com.cinematography.adminapi.cinematography.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.cinematography.adminapi.cinematography.entities.UserLoginOtpValue;

import jakarta.persistence.LockModeType;

@Repository
public interface UserLoginOtpRepository
                extends JpaRepository<UserLoginOtpValue, Long> {

        Optional<UserLoginOtpValue> findByChallengeId(
                        String challengeId);

        @Lock(LockModeType.PESSIMISTIC_WRITE)
        @Query("""
                        SELECT o FROM UserLoginOtpValue o
                        WHERE o.challengeId = :challengeId
                        """)
        Optional<UserLoginOtpValue> findByChallengeIdForUpdate(
                        @Param("challengeId") String challengeId);

        Optional<UserLoginOtpValue> findFirstByUserIdAndOtpPurposeOrderByCreatedAtDesc(
                        Long userId,
                        String otpPurpose);

        long countByUserIdAndOtpPurposeAndCreatedAtGreaterThanEqual(
                        Long userId,
                        String otpPurpose,
                        LocalDateTime createdAt);

        @Query("""
                        SELECT o FROM UserLoginOtpValue o
                        WHERE o.userId = :userId
                        AND o.otpPurpose = :otpPurpose
                        AND o.otpStatus IN ('PENDING', 'SENT')
                        """)
        List<UserLoginOtpValue> findActiveOtps(
                        @Param("userId") Long userId,
                        @Param("otpPurpose") String otpPurpose);

        @Query("""
                        SELECT o FROM UserLoginOtpValue o
                        WHERE o.otpStatus IN ('PENDING', 'SENT')
                        AND o.expiresAt <= :currentDateTime
                        """)
        List<UserLoginOtpValue> findExpiredOtps(
                        @Param("currentDateTime") LocalDateTime currentDateTime);

        @Query("""
                        SELECT COALESCE(SUM(o.attemptCount), 0)
                        FROM UserLoginOtpValue o
                        WHERE o.userId = :userId
                          AND o.otpPurpose = :purpose
                          AND o.createdAt >= :fromDate
                        """)
        long countVerificationAttempts(
                        @Param("userId") Long userId,
                        @Param("purpose") String purpose,
                        @Param("fromDate") LocalDateTime fromDate);
    List<UserLoginOtpValue> findByOtpStatusInAndExpiresAtLessThanEqualOrderByExpiresAtAscOtpIdAsc(
        List<String> statuses, LocalDateTime cutoff, org.springframework.data.domain.Pageable pageable);
}
