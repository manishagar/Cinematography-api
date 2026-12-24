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
import org.springframework.beans.factory.annotation.Value;
import org.springframework.transaction.annotation.Propagation;
@Service @RequiredArgsConstructor
public class AuthenticationSettingsAccessService {
    private final SessionAuthenticationService sessions;
    private final PasswordCredentialService credentials;
    private final JdbcTemplate db;
    @Value("${microservice.security.authentication-settings.admin-ids:}") private String adminIds;
    @Value("${microservice.security.authentication-settings.writes-enabled:false}") private boolean writesEnabled;
    public boolean writesEnabled(){return writesEnabled;}
    public record Actor(long id,String username,String ipAddress,String userAgent,String correlationId) {
        public Actor(long id,String username){this(id,username,null,null,null);}
    }
    @org.springframework.beans.factory.annotation.Autowired private com.cinematography.adminapi.cinematography.util.TrustedClientIpResolver trustedIp;
    private String auditAgent(HttpServletRequest request){String v=request.getHeader("User-Agent"); if(v==null)return null; v=v.replaceAll("[\\p{Cntrl}]", " "); return v.substring(0,Math.min(1000,v.length()));}
    private record Account(long id,String username,long role,boolean locked,boolean passwordEnabled,String password,String algorithm) {
        @Override public String toString(){return "Account[redacted]";}
    }
    private Account account(String bearer) {
        if(!sessions.enabled()) throw AuthenticationSettingsException.unavailable();
        var session=sessions.status(bearer,false);
        var rows=db.query("SELECT u.user_id,u.username,u.role_id,u.admin_locked,u.password_login_enabled,u.password,u.password_algorithm FROM dbo.users u JOIN dbo.user_sessions s ON s.user_id=u.user_id WHERE s.session_id=? AND u.status='ACTIVE'",(r,i)->new Account(r.getLong(1),r.getString(2),r.getLong(3),r.getBoolean(4),r.getBoolean(5),r.getString(6),r.getString(7)),session.sessionId());
        if(rows.size()!=1) throw new AuthenticationSettingsException(HttpStatus.FORBIDDEN,"Access denied");
        var a=rows.getFirst();
        if(a.role()!=1 || a.locked() || Arrays.stream(adminIds.split(",")).map(String::strip).noneMatch(v->v.equals(Long.toString(a.id())))) throw new AuthenticationSettingsException(HttpStatus.FORBIDDEN,"Access denied");
        return a;
    }
    @Transactional(propagation=Propagation.MANDATORY)
    public Actor read(String bearer) { var a=account(bearer); return new Actor(a.id(),a.username()); }
    @Transactional(propagation=Propagation.MANDATORY,noRollbackFor=AuthenticationSettingsException.ReauthenticationFailed.class)
    public Actor write(String bearer,String password,HttpServletRequest request) {
        sessions.checkOrigin(request);
        var a=account(bearer);
        if(!writesEnabled) throw new AuthenticationSettingsException(HttpStatus.SERVICE_UNAVAILABLE,"Configuration writes disabled until enforcement integration is verified");
        if(!a.passwordEnabled() || password==null || password.isBlank() || password.length()>1024) throw new AuthenticationSettingsException(HttpStatus.FORBIDDEN,"Password reauthentication required");
        // Existing session status holds the user lock in this transaction.
        db.update("INSERT dbo.user_security_settings(user_id,created_by) SELECT ?,'SYSTEM' WHERE NOT EXISTS (SELECT 1 FROM dbo.user_security_settings WHERE user_id=?)",a.id(),a.id());
        var now=LocalDateTime.now(ZoneOffset.UTC);
        var locked=db.queryForObject("SELECT reauth_locked_until FROM dbo.user_security_settings WHERE user_id=?",(r,i)->r.getTimestamp(1)==null?null:r.getTimestamp(1).toLocalDateTime(),a.id());
        if(locked!=null && locked.isAfter(now)) throw new AuthenticationSettingsException.ReauthenticationFailed(HttpStatus.TOO_MANY_REQUESTS);
        if(locked!=null) db.update("UPDATE dbo.user_security_settings SET reauth_failures=0,reauth_locked_until=NULL WHERE user_id=?",a.id());
        if(!credentials.matches(password,a.password(),a.algorithm())) {
            db.update("UPDATE dbo.user_security_settings SET reauth_failures=reauth_failures+1,reauth_locked_until=CASE WHEN reauth_failures+1>=5 THEN ? ELSE NULL END WHERE user_id=?",now.plusMinutes(15),a.id());
            throw new AuthenticationSettingsException.ReauthenticationFailed(HttpStatus.FORBIDDEN);
        }
        db.update("UPDATE dbo.user_security_settings SET reauth_failures=0,reauth_locked_until=NULL WHERE user_id=?",a.id());
        return new Actor(a.id(),a.username(),trustedIp.resolveClientIp(request),auditAgent(request),UUID.randomUUID().toString());
    }
}

