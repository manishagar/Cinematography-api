package com.cinematography.adminapi.cinematography.repository;

import java.time.LocalDateTime;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.cinematography.adminapi.cinematography.entities.OtpRateLimitValue;
import com.cinematography.adminapi.cinematography.enums.OtpRateLimitType;

@Repository
public interface OtpRateLimitRepository
        extends JpaRepository<OtpRateLimitValue, Long> {

    Optional<OtpRateLimitValue> findByLimitTypeAndKeyHash(
            OtpRateLimitType limitType,
            String keyHash
    );

    @Query(
        value = """
            SELECT o.*
            FROM dbo.otp_rate_limits AS o
                WITH (UPDLOCK, HOLDLOCK)
            WHERE o.limit_type = :limitType
              AND o.key_hash = :keyHash
            """,
        nativeQuery = true
    )
    Optional<OtpRateLimitValue> findForUpdate(
            @Param("limitType") String limitType,
            @Param("keyHash") String keyHash
    );

    @Modifying
    @Query("""
        DELETE FROM OtpRateLimitValue o
        WHERE o.expiresAt <= :currentDateTime
        """)
    int deleteExpiredRateLimits(
            @Param("currentDateTime")
            LocalDateTime currentDateTime
    );
}