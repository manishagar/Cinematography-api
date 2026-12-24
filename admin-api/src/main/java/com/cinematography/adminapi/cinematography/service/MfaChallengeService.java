package com.cinematography.adminapi.cinematography.service;

import java.security.SecureRandom;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Arrays;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import lombok.RequiredArgsConstructor;

/** Internal only. Never expose create directly to an unauthenticated client. */
@Service
@RequiredArgsConstructor
public class MfaChallengeService {
    private final JdbcTemplate db;
    private final MfaPolicyService policies;
    private final MfaSecretCipher cipher;
    private final TotpService totp;
    private final RecoveryCodeConsumptionService recoveryCodes;
    private final SecureRandom random = new SecureRandom();

    public record Challenge(String challengeId, int expiresInSeconds) {}
    public enum Outcome { VERIFIED, INVALID, EXPIRED, LOCKED, UNAVAILABLE }
    public record Verification(Outcome outcome, Long userId, String loginMethod) {}
    private record Credential(String secret, long lastStep) {}
    private record Pending(long userId, String method, int attempts, int maxAttempts,
                           boolean consumed, boolean expired, Long version) {}

    // Caller must have successfully verified the first factor for this account.
    @Transactional
    public Challenge create(long userId, String loginMethod) {
        if (!"PASSWORD".equals(loginMethod) && !"EMAIL_OTP".equals(loginMethod))
            throw new IllegalArgumentException("Unsupported login method");
        var policy = policies.current();
        if (!policy.enabled() || credential(userId) == null)
            throw new IllegalStateException("MFA unavailable");
        byte[] token = new byte[32];
        random.nextBytes(token);
        String id = Base64.getUrlEncoder().withoutPadding().encodeToString(token);
        db.update("""
            INSERT INTO dbo.user_mfa_challenges
            (challenge_hash,user_id,login_method,expires_at,attempts,consumed,max_attempts,policy_version,created_at)
            VALUES (?,?,?,DATEADD(minute,?,SYSUTCDATETIME()),0,0,?,?,SYSUTCDATETIME())
            """, hash(id),userId,loginMethod,policy.expiryMinutes(),policy.maxAttempts(),policy.version());
        return new Challenge(id,policy.expiryMinutes()*60);
    }

    @Transactional
    public Verification verify(String challengeId, String code) {
        return verifyFor(challengeId,code,null,null);
    }

    @Transactional
    public Verification verifyFor(String challengeId,String code,Long expectedUser,String expectedMethod) {
        if (challengeId == null || !challengeId.matches("[A-Za-z0-9_-]{43}"))
            return failure(Outcome.INVALID);
        String hash = hash(challengeId);
        var policy = policies.current();
        if (!policy.enabled()) return failure(Outcome.UNAVAILABLE);
        // Lock account credential before challenge to keep a consistent lock order.
        var owners = db.query("SELECT user_id FROM dbo.user_mfa_challenges WHERE challenge_hash=?",
            (rs,n)->rs.getLong(1),hash);
        if (owners.isEmpty() || (expectedUser!=null && !expectedUser.equals(owners.get(0)))) return failure(Outcome.INVALID);
        Credential credential = credential(owners.get(0));
        if (credential == null) return failure(Outcome.UNAVAILABLE);
        var rows = db.query("""
            SELECT user_id,login_method,attempts,max_attempts,consumed,policy_version,
            CASE WHEN expires_at<=SYSUTCDATETIME() THEN 1 ELSE 0 END AS expired
            FROM dbo.user_mfa_challenges WITH (UPDLOCK,HOLDLOCK) WHERE challenge_hash=?
            """, (rs,n)->new Pending(rs.getLong("user_id"),rs.getString("login_method"),
            rs.getInt("attempts"),rs.getInt("max_attempts"),rs.getBoolean("consumed"),
            rs.getBoolean("expired"),rs.getObject("policy_version",Long.class)),hash);
        if (rows.isEmpty()) return failure(Outcome.INVALID);
        Pending p = rows.get(0);
        if ((expectedUser!=null && p.userId()!=expectedUser) || (expectedMethod!=null && !expectedMethod.equals(p.method()))) return failure(Outcome.INVALID);
        if (p.consumed()) return failure(Outcome.INVALID);
        if (p.expired()) return failure(Outcome.EXPIRED);
        if (p.version()==null || p.version()!=policy.version()) return failure(Outcome.UNAVAILABLE);
        if (p.attempts()>=p.maxAttempts()) return failure(Outcome.LOCKED);
        // The account credential lock above serializes attempts across challenges and login methods.
        Integer recent = db.queryForObject("""
            SELECT COUNT(*) FROM dbo.user_mfa_login_attempts
            WHERE user_id=? AND attempted_at>DATEADD(minute,-15,SYSUTCDATETIME())
            """, Integer.class, p.userId());
        if (recent != null && recent >= policy.maxAttempts()) return failure(Outcome.LOCKED);
        db.update("INSERT INTO dbo.user_mfa_login_attempts(user_id,attempted_at) VALUES (?,SYSUTCDATETIME())",p.userId());
        boolean recovery = code != null && code.matches("[0-9a-fA-F]{32}");
        long step = -1;
        boolean valid;
        if (recovery) {
            valid = recoveryCodes.consume(p.userId(), code);
        } else {
            byte[] secret = cipher.decrypt(p.userId(), credential.secret());
            try { step = totp.verify(secret, code, Instant.now().getEpochSecond(), credential.lastStep()); }
            finally { Arrays.fill(secret, (byte)0); }
            valid = step >= 0;
        }
        if (!valid) {
            db.update("UPDATE dbo.user_mfa_challenges SET attempts=attempts+1 WHERE challenge_hash=?",hash);
            return failure(p.attempts()+1>=p.maxAttempts()?Outcome.LOCKED:Outcome.INVALID);
        }
        if (!recovery && db.update("UPDATE dbo.user_mfa SET last_step=? WHERE user_id=? AND enabled=1 AND last_step<?",step,p.userId(),step)!=1)
            throw new IllegalStateException("MFA credential changed");
        if (db.update("UPDATE dbo.user_mfa_challenges SET consumed=1,consumed_at=SYSUTCDATETIME() WHERE challenge_hash=? AND consumed=0 AND expires_at>SYSUTCDATETIME()",hash)!=1)
            throw new IllegalStateException("MFA challenge expired or changed");
        return new Verification(Outcome.VERIFIED,p.userId(),p.method());
    }

    private Credential credential(long userId) {
        var rows=db.query("""
            SELECT m.secret_cipher,m.last_step FROM dbo.users u WITH (UPDLOCK,HOLDLOCK)
            JOIN dbo.user_mfa m WITH (UPDLOCK,HOLDLOCK) ON m.user_id=u.user_id
            WHERE u.user_id=? AND u.status='ACTIVE' AND m.enabled=1
            """,(rs,n)->new Credential(rs.getString(1),rs.getLong(2)),userId);
        return rows.isEmpty()?null:rows.get(0);
    }
    private static Verification failure(Outcome outcome) { return new Verification(outcome,null,null); }
    private static String hash(String token) {
        try { return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.US_ASCII))); }
        catch(NoSuchAlgorithmException e) { throw new IllegalStateException(e); }
    }
}
