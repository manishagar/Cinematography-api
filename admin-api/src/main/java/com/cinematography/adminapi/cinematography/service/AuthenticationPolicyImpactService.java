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
@Service @RequiredArgsConstructor
public class AuthenticationPolicyImpactService {
    private final JdbcTemplate db;
    private final AuthenticationSettingsMapper mapper;
    public AuthenticationPolicyImpactDetails preview(AuthenticationSettingsValue current, AuthenticationSettingsUpdateDetails next) {
        var result=new AuthenticationPolicyImpactDetails(); result.setExpectedVersion(current.getSettingsVersion());
        var changes=mapper.changed(current,next);
        var warnings=new ArrayList<String>();
        warnings.add("Estimate at preview time; concurrent activity may change the result. Other security policies are not included.");
        var rows=db.query("SELECT user_id,session_id,login_at,last_activity_at,idle_expires_at,expires_at FROM dbo.user_sessions WHERE session_status='ACTIVE' AND expires_at>SYSUTCDATETIME() AND idle_expires_at>SYSUTCDATETIME()",(r,i)->Map.entry(r.getLong(1),new SessionPolicyReconciliationService.Row(r.getString(2),r.getObject(3,LocalDateTime.class),r.getObject(4,LocalDateTime.class),r.getObject(5,LocalDateTime.class),r.getObject(6,LocalDateTime.class))));
        var grouped=new HashMap<Long,List<SessionPolicyReconciliationService.Row>>();
        for(var row:rows)grouped.computeIfAbsent(row.getKey(),k->new ArrayList<>()).add(row.getValue());
        long affected=0, revoked=0; var now=LocalDateTime.now(ZoneOffset.UTC);
        for(var group:grouped.values()) {var plan=SessionPolicyReconciliationService.plan(group,next.getSessionIdleTimeoutMinutes(),next.getSessionMaxDurationHours(),next.getMaxActiveSessions(),now); affected+=plan.size();revoked+=plan.stream().filter(SessionPolicyReconciliationService.Decision::revoke).count();}
        result.setAffectedSessions(affected);warnings.add("Estimated revocations: "+revoked);warnings.add("Changed policy fields: "+changes.size());
        result.setWarnings(List.copyOf(warnings)); return result;
    }
}

