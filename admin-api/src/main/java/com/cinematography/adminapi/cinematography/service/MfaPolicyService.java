package com.cinematography.adminapi.cinematography.service;
import org.springframework.stereotype.Service;
import lombok.RequiredArgsConstructor;
@Service @RequiredArgsConstructor
public class MfaPolicyService {
 private final AuthenticationPolicyService policies;
 public record Policy(boolean enabled, boolean superAdminRequired, boolean adminRequired,
 int expiryMinutes, int maxAttempts, int recoveryCount, int retentionDays, long version) {}
 // Explicit account classification; no assumption that role 1 means Super Admin.
 @org.springframework.beans.factory.annotation.Value("${app.mfa.super-admin-user-ids:}") private String superAdminIds;
 public boolean required(Policy p,long userId){
  if(!p.enabled()) return false;
  if(superAdminIds==null || superAdminIds.isBlank()) return p.superAdminRequired() || p.adminRequired();
  boolean superAdmin=java.util.Arrays.stream(superAdminIds.split(",")).map(String::strip).anyMatch(v->v.equals(Long.toString(userId)));
  return superAdmin ? p.superAdminRequired() : p.adminRequired();
 }
 public Policy current(){
  return map(policies.current());
 }
 public Policy currentLocked(){ return map(policies.currentLocked()); }
 private Policy map(com.cinematography.adminapi.cinematography.dtos.AuthenticationSettingsDetails p){
  return new Policy(Boolean.TRUE.equals(p.getMfaEnabled()),Boolean.TRUE.equals(p.getMfaRequiredSuperAdmin()),Boolean.TRUE.equals(p.getMfaRequiredAdmin()),
   range(p.getMfaChallengeExpiryMinutes(),1,10),range(p.getMfaMaxAttempts(),3,10),range(p.getMfaRecoveryCodeCount(),5,10),range(p.getMfaChallengeRetentionDays(),1,365),java.util.Objects.requireNonNull(p.getSettingsVersion()));
 }
 static int range(Integer value,int min,int max){if(value==null||value<min||value>max)throw new IllegalStateException("Invalid MFA policy");return value;}
}
