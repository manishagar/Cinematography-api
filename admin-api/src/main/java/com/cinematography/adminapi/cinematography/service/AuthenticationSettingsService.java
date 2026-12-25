package com.cinematography.adminapi.cinematography.service;

import java.util.*;
import java.time.*;
import org.springframework.stereotype.Service;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import lombok.RequiredArgsConstructor;
import com.cinematography.adminapi.cinematography.dtos.*;
import com.cinematography.adminapi.cinematography.entities.*;
import com.cinematography.adminapi.cinematography.repository.*;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.Validator;
import org.springframework.transaction.support.*;
import org.springframework.data.domain.Page;
import org.springframework.dao.OptimisticLockingFailureException;
import com.cinematography.adminapi.cinematography.validator.*;
@Service @RequiredArgsConstructor
public class AuthenticationSettingsService {
    private final AuthenticationSettingsRepository repository;
    private final AuthenticationSettingsMapper mapper;
    private final AuthenticationSettingsHistoryService history;
    private final AuthenticationSettingsCacheService cache;
    private final AuthenticationPolicyImpactService impact;
    private final AuthenticationSettingsAccessService access;
    private final AuthenticationSettingsValidator validator;
    private final AuthenticationSettingsRestoreValidator restoreValidator;
    @org.springframework.beans.factory.annotation.Autowired private MfaGlobalPolicyRevocationService mfaRevocation;
    @org.springframework.beans.factory.annotation.Value("${app.mfa.enforcement-editing-enabled:false}") private boolean enforcementEditingEnabled;
    @org.springframework.beans.factory.annotation.Autowired private JdbcTemplate db;
    private static final Set<String> ENFORCEMENT = Set.of("mfaEnabled","mfaRequiredSuperAdmin","mfaRequiredAdmin");
    private AuthenticationSettingsValue load() { return repository.findById(1L).orElseThrow(AuthenticationSettingsException::unavailable); }
    private void validate(Object body,Validator v) {
        if(body==null) throw AuthenticationSettingsException.invalid();
        var errors=new BeanPropertyBindingResult(body,"authenticationSettings"); v.validate(body,errors);
        if(errors.hasErrors()) throw new AuthenticationSettingsException(HttpStatus.BAD_REQUEST,"Invalid fields: "+errors.getFieldErrors().stream().map(e->e.getField()).distinct().collect(java.util.stream.Collectors.joining(", ")));
    }
    private void version(AuthenticationSettingsValue current,Long expected) {
        if(!Objects.equals(current.getSettingsVersion(),expected)) throw AuthenticationSettingsException.conflict();
    }
    @Transactional public Map<String,Boolean> editability(String bearer){access.read(bearer);return Map.of("writesEnabled",access.writesEnabled(),"enforcementEditingEnabled",access.writesEnabled() && enforcementEditingEnabled);}
    @Transactional public AuthenticationSettingsDetails current(String bearer) { access.read(bearer); return mapper.details(load()); }
    @Transactional public AuthenticationSettingsHistoryDetails defaults(String bearer) {
        access.read(bearer); var dto=new AuthenticationSettingsHistoryDetails(); org.springframework.beans.BeanUtils.copyProperties(history.version(0),dto); return dto;
    }
    @Transactional public Page<AuthenticationSettingsHistoryDetails> history(String bearer,int page,int size) { access.read(bearer); return history.page(page,size); }
    @Transactional public AuthenticationSettingsHistoryDetails historyVersion(String bearer,long version) {
        access.read(bearer); if(version<0) throw AuthenticationSettingsException.invalid();
        var dto=new AuthenticationSettingsHistoryDetails(); org.springframework.beans.BeanUtils.copyProperties(history.version(version),dto); return dto;
    }
    @Transactional public AuthenticationPolicyImpactDetails preview(String bearer,AuthenticationSettingsUpdateDetails body) {
        access.read(bearer); validate(body,validator); var current=load(); version(current,body.getExpectedVersion()); requireWritableChanges(mapper.changed(current,body)); return impact.preview(current,body);
    }
    @Transactional(noRollbackFor=AuthenticationSettingsException.ReauthenticationFailed.class)
    public AuthenticationSettingsDetails update(String bearer,String password,HttpServletRequest request,AuthenticationSettingsUpdateDetails body) {
        var actor=access.write(bearer,password,request); validate(body,validator); return persist(load(),body,actor,null);
    }
    @Transactional(noRollbackFor=AuthenticationSettingsException.ReauthenticationFailed.class)
    public AuthenticationSettingsDetails restore(String bearer,String password,HttpServletRequest request,AuthenticationSettingsRestoreDetails body) {
        var actor=access.write(bearer,password,request); validate(body,restoreValidator); var current=load(); version(current,body.getExpectedVersion());
        var next=history.restoreRequest(body.getRestoreVersion(),body.getExpectedVersion(),body.getChangeReason()); validate(next,validator); return persist(current,next,actor,body.getRestoreVersion());
    }
    @Transactional public AuthenticationPolicyImpactDetails restorePreview(String bearer,AuthenticationSettingsRestoreDetails body) {
        access.read(bearer); validate(body,restoreValidator); var current=load(); version(current,body.getExpectedVersion());
        var next=history.restoreRequest(body.getRestoreVersion(),body.getExpectedVersion(),body.getChangeReason()); validate(next,validator); requireWritableChanges(mapper.changed(current,next)); return impact.preview(current,next);
    }
    private void requireWritableChanges(java.util.Collection<String> changed) {
        var allowed = new HashSet<>(Set.of("mfaChallengeExpiryMinutes","mfaMaxAttempts","mfaChallengeRetentionDays","mfaRecoveryCodeCount"));
        if(enforcementEditingEnabled) allowed.addAll(ENFORCEMENT);
        if(!allowed.containsAll(changed)) throw new AuthenticationSettingsException(HttpStatus.FORBIDDEN,"Requested policy changes are not enabled");
    }
    private AuthenticationSettingsDetails persist(AuthenticationSettingsValue current,AuthenticationSettingsUpdateDetails body,AuthenticationSettingsAccessService.Actor actor,Long restored) {
        version(current,body.getExpectedVersion()); var changed=mapper.changed(current,body); if(changed.isEmpty()) throw AuthenticationSettingsException.conflict();
        requireWritableChanges(changed);
        long previous=current.getSettingsVersion(); String before=history.snapshot();
        mapper.apply(body,current); current.setModifiedAt(LocalDateTime.now(ZoneOffset.UTC)); current.setModifiedBy(actor.username()); current.setChangeReason(body.getChangeReason().strip());
        try { repository.saveAndFlush(current); } catch(OptimisticLockingFailureException ex) { throw AuthenticationSettingsException.conflict(); }
        long next=current.getSettingsVersion(); if(next!=previous+1) throw AuthenticationSettingsException.conflict();
        // The flushed policy row is locked until commit; enrollment and login use the same policy lock.
        if(changed.stream().anyMatch(ENFORCEMENT::contains)) {
            if(!Boolean.TRUE.equals(body.getMfaEnabled()) && db.queryForObject(
                "SELECT COUNT(*) FROM dbo.user_mfa WHERE enabled=1",Integer.class)>0)
                throw new AuthenticationSettingsException(HttpStatus.CONFLICT,"Global MFA cannot be disabled while authenticators are enrolled");
            // Conservative initial rollout: require every active role-1 account to be enrolled
            // before either mandatory policy is enabled, regardless of its classification.
            if(Boolean.TRUE.equals(body.getMfaRequiredAdmin()) || Boolean.TRUE.equals(body.getMfaRequiredSuperAdmin())) {
                if(db.queryForObject("SELECT COUNT(*) FROM dbo.users u WHERE u.role_id=1 AND u.status='ACTIVE' AND NOT EXISTS (SELECT 1 FROM dbo.user_mfa m WHERE m.user_id=u.user_id AND m.enabled=1)",Integer.class)>0)
                    throw new AuthenticationSettingsException(HttpStatus.CONFLICT,"All active administrators must enroll before mandatory MFA is enabled");
            }
        }
        mfaRevocation.afterPolicyChange(changed);
        history.append(previous,next,before,history.snapshot(),changed,restored,actor,current.getChangeReason());
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization(){ @Override public void afterCommit(){cache.invalidate();} });
        return mapper.details(current);
    }
}

