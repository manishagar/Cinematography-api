package com.cinematography.adminapi.cinematography.controller;

import java.util.*;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import com.cinematography.adminapi.cinematography.service.AuthenticationSettingsAccessService;
import lombok.RequiredArgsConstructor;

@RestController
@RequiredArgsConstructor
@Transactional
@RequestMapping("/admin/users/admin/operations/audit/cases")
public class Phase6IncidentController {
    private final JdbcTemplate db;
    private final AuthenticationSettingsAccessService access;

    public record Change(long auditId, String status, String note, String password, int version, String assignedTo, String priority) {
        @Override
        public String toString() {
            return "Change[redacted]";
        }
    }

    @GetMapping
    public List<Map<String, Object>> list(@RequestHeader("Authorization") String bearer) {
        access.read(bearer);
        return db.queryForList(
                "SELECT TOP (200) audit_id,case_status,note,updated_by,version,assigned_to,priority FROM dbo.phase6_incident ORDER BY updated_at DESC,audit_id DESC");
    }

    @GetMapping("/pending")
    public List<Map<String,Object>> pending(@RequestHeader("Authorization") String bearer){
        access.read(bearer);
        return db.queryForList("SELECT TOP (200) a.audit_id,a.username,a.action FROM dbo.user_session_audit a WHERE (a.action_status='FAILED' OR a.action IN ('REFRESH_TOKEN_REUSE','SESSION_LIMIT_EXCEEDED')) AND NOT EXISTS (SELECT 1 FROM dbo.phase6_incident c WHERE c.audit_id=a.audit_id) ORDER BY a.created_at DESC,a.audit_id DESC");
    }
    @GetMapping("/assignees")
    public List<String> assignees(@RequestHeader("Authorization") String bearer){access.read(bearer);return db.queryForList("SELECT username FROM dbo.users WHERE role_id=1 AND status='ACTIVE' AND admin_locked=0 ORDER BY username",String.class);}
    @GetMapping("/retention-preview")
    public Map<String,Object> retention(@RequestHeader("Authorization") String bearer,@RequestParam(defaultValue="90") int days){access.read(bearer);if(days<30||days>3650)throw new ResponseStatusException(HttpStatus.BAD_REQUEST);return Map.of("days",days,"eligible",db.queryForObject("SELECT COUNT_BIG(*) FROM dbo.phase6_incident WHERE case_status='RESOLVED' AND updated_at<DATEADD(day,?,SYSUTCDATETIME())",Long.class,-days));}
    @PostMapping
    public Map<String, Object> save(@RequestHeader("Authorization") String bearer, @RequestBody Change c,
            HttpServletRequest request) {
        if (c.auditId() <= 0 || c.version() < 0 || c.status() == null
                || !Set.of("OPEN", "IN_REVIEW", "RESOLVED").contains(c.status()) || c.note() == null
                || c.note().isBlank() || c.note().length() > 1000)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid incident change");
        var actor = access.write(bearer, c.password(), request);
        if(c.priority()==null || !Set.of("LOW","MEDIUM","HIGH","CRITICAL").contains(c.priority())) throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Invalid priority");
        String assignee=c.assignedTo()==null||c.assignedTo().isBlank()?null:c.assignedTo().strip();
        if(assignee!=null && (assignee.length()>50 || db.queryForObject("SELECT COUNT(*) FROM dbo.users WHERE username=? AND role_id=1 AND status='ACTIVE' AND admin_locked=0",Integer.class,assignee)!=1)) throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Invalid assignee");
        if (c.version() == 0) {
            int n = db.update(
                    "INSERT INTO dbo.phase6_incident(audit_id,case_status,note,updated_by,version) SELECT audit_id,?,?,?,1 FROM dbo.user_session_audit WHERE audit_id=? AND (action_status='FAILED' OR action IN ('REFRESH_TOKEN_REUSE','SESSION_LIMIT_EXCEEDED')) AND NOT EXISTS (SELECT 1 FROM dbo.phase6_incident WITH (UPDLOCK,HOLDLOCK) WHERE audit_id=?)",
                    c.status(), c.note(), actor.username(), c.auditId(), c.auditId());
            if (n != 1)
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Event unavailable or case exists");
        } else {
            int n = db.update(
                    "UPDATE dbo.phase6_incident SET case_status=?,note=?,updated_by=?,updated_at=SYSUTCDATETIME(),version=version+1 WHERE audit_id=? AND version=?",
                    c.status(), c.note(), actor.username(), c.auditId(), c.version());
            if (n != 1)
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Reload case before editing");
        }
        db.update("UPDATE dbo.phase6_incident SET assigned_to=?,priority=? WHERE audit_id=?",assignee,c.priority(),c.auditId());
        db.update("INSERT INTO dbo.phase6_incident_history(audit_id,case_status,note,actor,version,assigned_to,priority) VALUES(?,?,?,?,?,?,?)",
                c.auditId(), c.status(), c.note(), actor.username(), c.version() + 1,assignee,c.priority());
        return Map.of("saved", true);
    }

    @GetMapping("/{id}/history")
    public List<Map<String, Object>> history(@RequestHeader("Authorization") String bearer, @PathVariable long id) {
        access.read(bearer);
        return db.queryForList(
                "SELECT TOP (200) assigned_to,priority,case_status,note,actor,version,changed_at FROM dbo.phase6_incident_history WHERE audit_id=? ORDER BY version DESC",
                id);
    }
}
