package com.cinematography.adminapi.cinematography.service;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** Called only while the outer verification transaction holds the account lock.
 * The attempt table must not have a foreign key to the locked account row.
 */
@Service
@RequiredArgsConstructor
public class MfaLoginAttemptService {
    private final JdbcTemplate db;

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public boolean admit(long userId, int maxAttempts) {
        Integer recent = db.queryForObject("""
            SELECT COUNT(*) FROM dbo.user_mfa_login_attempts
            WHERE user_id=? AND attempted_at>DATEADD(minute,-15,SYSUTCDATETIME())
            """, Integer.class, userId);
        if (recent == null || recent >= maxAttempts) return false;
        db.update("INSERT INTO dbo.user_mfa_login_attempts(user_id,attempted_at) VALUES (?,SYSUTCDATETIME())", userId);
        return true;
    }
}
