package com.cinematography.notificationapi.controller;
import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import com.cinematography.notificationapi.service.NotificationRuleDecision.Condition;
@RestController
@RequestMapping("/internal/notifications/rules/conditions")
public class NotificationConditionController {
 private final JdbcTemplate db;
 @Value("${app.notification.management-writes-enabled:false}") private boolean writes;
 public NotificationConditionController(JdbcTemplate db){this.db=db;}
 @GetMapping @Transactional public Object get(){long v=db.queryForObject("SELECT version_no FROM dbo.phase7_rule_condition_set WITH (HOLDLOCK) WHERE rule_code='LOGIN_SUCCESS'",Long.class);return Map.of("version",v,"items",db.queryForList("SELECT priority,recipient_domain AS domain,decision FROM dbo.phase7_rule_condition WHERE rule_code='LOGIN_SUCCESS' ORDER BY priority"));}
 @PutMapping @Transactional public Object save(@RequestBody Change input){
 if(!writes||input.actorId()==null)throw new ResponseStatusException(HttpStatus.FORBIDDEN);
 if(input.version()==null||input.items()==null||input.items().size()>100)throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
 Set<Integer> priorities=new HashSet<>();
 for(var c:input.items())if(c==null||c.priority()<1||c.priority()>1000||!priorities.add(c.priority())||c.domain()==null||c.domain().length()>253||(!c.domain().isEmpty()&&!c.domain().matches("[A-Za-z0-9-]+(\\.[A-Za-z0-9-]+)+"))||!("SEND".equals(c.decision())||"SKIP".equals(c.decision())))throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
 if(db.update("UPDATE dbo.phase7_rule_condition_set SET version_no=version_no+1 WHERE rule_code='LOGIN_SUCCESS' AND version_no=?",input.version())!=1)throw new ResponseStatusException(HttpStatus.CONFLICT);
 db.update("DELETE FROM dbo.phase7_rule_condition WHERE rule_code='LOGIN_SUCCESS'");
 for(var c:input.items())db.update("INSERT dbo.phase7_rule_condition(rule_code,priority,recipient_domain,decision) VALUES('LOGIN_SUCCESS',?,?,?)",c.priority(),c.domain().toLowerCase(Locale.ROOT),c.decision());
 db.update("INSERT dbo.phase7_management_audit(action_type,object_code,actor_id) VALUES('RULE','LOGIN_SUCCESS',?)",input.actorId());return Map.of("status","SAVED");
 }
 public record Change(Long version,List<Condition> items,Long actorId){}
}
