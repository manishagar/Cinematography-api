package com.cinematography.adminapi.cinematography.service;
import com.cinematography.cust.service.JwtService;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import lombok.RequiredArgsConstructor;
@Service @RequiredArgsConstructor
public class MfaStatusService {
 private final JdbcTemplate db;
 private final SessionAuthenticationService sessions;
 private final JwtService jwt;
 private final MfaPolicyService policies;
 private final MfaEnrollmentService enrollment;
 public record Status(boolean policyEnabled,boolean enrolled,long recoveryCodesRemaining,boolean enrollmentAvailable){}
 @Transactional public Status status(String bearer){
  sessions.status(bearer,false);
  String username=jwt.validateToken(bearer.substring(7)).getPayload().getSubject();
  long id=db.queryForObject("SELECT user_id FROM dbo.users WHERE username=? AND status='ACTIVE'",Long.class,username);
  boolean enrolled=Boolean.TRUE.equals(db.queryForObject("SELECT CASE WHEN EXISTS(SELECT 1 FROM dbo.user_mfa WHERE user_id=? AND enabled=1) THEN 1 ELSE 0 END",Boolean.class,id));
  long count=db.queryForObject("SELECT COUNT_BIG(*) FROM dbo.user_mfa_recovery_codes WHERE user_id=? AND used_at IS NULL AND revoked_at IS NULL",Long.class,id);
  return new Status(policies.current().enabled(),enrolled,count,enrollment.available());
 }
}
