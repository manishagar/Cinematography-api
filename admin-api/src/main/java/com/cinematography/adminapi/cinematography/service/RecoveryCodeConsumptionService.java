package com.cinematography.adminapi.cinematography.service;
import org.springframework.stereotype.Service;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Propagation;
import lombok.RequiredArgsConstructor;
@Service @RequiredArgsConstructor public class RecoveryCodeConsumptionService {
 private final JdbcTemplate db;
 private final RecoveryCodeGenerator generator;
 // Internal only: caller must validate an MFA challenge and lock the user first.
 @Transactional(propagation=Propagation.MANDATORY)
 public boolean consume(long userId,String code){
  if(code==null||!code.matches("[0-9a-fA-F]{32}"))return false;
  return db.update("UPDATE dbo.user_mfa_recovery_codes SET used_at=SYSUTCDATETIME() WHERE user_id=? AND code_hash=? AND used_at IS NULL AND revoked_at IS NULL",userId,generator.hash(code))==1;
 }
}
