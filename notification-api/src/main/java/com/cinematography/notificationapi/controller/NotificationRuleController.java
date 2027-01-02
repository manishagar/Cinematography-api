package com.cinematography.notificationapi.controller;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.transaction.annotation.Transactional;
import java.util.Map;
import lombok.RequiredArgsConstructor;
@RestController @RequiredArgsConstructor
@RequestMapping("/internal/notifications/rules")
public class NotificationRuleController {
 private final JdbcTemplate db;
 @org.springframework.beans.factory.annotation.Value("${app.notification.management-writes-enabled:false}") private boolean writesEnabled;
 @GetMapping public Object list(){return db.queryForList("SELECT rule_code,channel,enabled,priority,recipient_domain FROM dbo.phase7_rule ORDER BY rule_code");}
 @PutMapping("/{code}") @Transactional public Map<String,Object> save(@PathVariable("code") String code,@Valid @RequestBody Rule request){
  if(!writesEnabled) throw new ResponseStatusException(HttpStatus.FORBIDDEN,"Notification management writes disabled");
  if(!code.matches("[A-Z][A-Z0-9_]{0,49}")) throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Invalid rule code");
  if(!"LOGIN_SUCCESS".equals(code) && !Boolean.TRUE.equals(request.enabled())) throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Only login success can be disabled");
  if(request.priority()!=null&&(request.priority()<1||request.priority()>1000))throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
  if(request.recipientDomain()!=null&&!request.recipientDomain().isEmpty()&&!request.recipientDomain().matches("[A-Za-z0-9-]+(\\.[A-Za-z0-9-]+)+"))throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
  if(request.actorId()==null)throw new ResponseStatusException(HttpStatus.FORBIDDEN);
  int exists=db.queryForObject("SELECT COUNT(*) FROM dbo.phase7_rule WITH (UPDLOCK,HOLDLOCK) WHERE rule_code=?",Integer.class,code);
  if(exists==0) db.update("INSERT INTO dbo.phase7_rule(rule_code,channel,enabled) VALUES (?,?,?)",code,"EMAIL",request.enabled());
  else db.update("UPDATE dbo.phase7_rule SET enabled=? WHERE rule_code=? AND channel='EMAIL'",request.enabled(),code);
  if(exists!=0 && db.queryForObject("SELECT COUNT(*) FROM dbo.phase7_rule WHERE rule_code=? AND channel='EMAIL'",Integer.class,code)==0) throw new ResponseStatusException(HttpStatus.CONFLICT,"Unsupported channel");
  db.update("UPDATE dbo.phase7_rule SET priority=COALESCE(?,priority),recipient_domain=COALESCE(?,recipient_domain) WHERE rule_code=?",request.priority(),request.recipientDomain(),code);
  db.update("INSERT INTO dbo.phase7_management_audit(action_type,object_code,actor_id) VALUES (?,?,?)","RULE",code,request.actorId());
  return Map.of("ruleCode",code,"channel","EMAIL","enabled",request.enabled());
 }
 @PutMapping("/{code}/archive") @Transactional public Object archive(@PathVariable("code") String code,@RequestBody Archive input){if(!writesEnabled||input.actorId()==null)throw new ResponseStatusException(HttpStatus.FORBIDDEN);if("LOGIN_SUCCESS".equals(code))throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Active rule protected");if(db.update("DELETE FROM dbo.phase7_rule WHERE rule_code=?",code)!=1)throw new ResponseStatusException(HttpStatus.NOT_FOUND);db.update("INSERT INTO dbo.phase7_management_audit(action_type,object_code,actor_id) VALUES (?,?,?)","RULE_DELETE",code,input.actorId());return Map.of("status","DELETED");}
 public record Archive(Long actorId){}
 public record Rule(@NotNull Boolean enabled, Long actorId,Integer priority,@Size(max=253) String recipientDomain){}
}
