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
@RequestMapping("/internal/notifications/templates")
public class NotificationTemplateController {
 private final JdbcTemplate db;
 @org.springframework.beans.factory.annotation.Value("${app.notification.management-writes-enabled:false}") private boolean writesEnabled;
 @GetMapping public Object list(){return db.queryForList("SELECT template_code,subject,body,version_no FROM dbo.phase7_template WHERE archived=0 ORDER BY template_code");}
 @GetMapping("/{code}/versions") public Object versions(@PathVariable("code") String code){return db.queryForList("SELECT TOP (100) version_no,subject,body,actor_id,CONVERT(varchar(33),created_at,126)+'Z' created_at FROM dbo.phase7_template_version WHERE template_code=? ORDER BY version_no DESC",code);}
 @PutMapping("/{code}") @Transactional public Map<String,String> save(@PathVariable("code") String code,@Valid @RequestBody Template request){
  if(!writesEnabled) throw new ResponseStatusException(HttpStatus.FORBIDDEN,"Notification management writes disabled");
  if(!code.matches("[A-Z][A-Z0-9_]{0,49}")) throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Invalid template code");
  if("LOGIN_SUCCESS".equals(code) && !request.body().contains("{{originalBody}}")) throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"LOGIN_SUCCESS requires originalBody placeholder");
  int exists=db.queryForObject("SELECT COUNT(*) FROM dbo.phase7_template WITH (UPDLOCK,HOLDLOCK) WHERE template_code=?",Integer.class,code);
  if(request.actorId()==null || request.expectedVersion()==null) throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
  long current=exists==0?0:db.queryForObject("SELECT version_no FROM dbo.phase7_template WHERE template_code=?",Long.class,code);
  if(current!=request.expectedVersion()) throw new ResponseStatusException(HttpStatus.CONFLICT,"Template changed; reload");
  if(exists==0) db.update("INSERT INTO dbo.phase7_template(template_code,subject,body) VALUES (?,?,?)",code,request.subject(),request.body());
  else db.update("UPDATE dbo.phase7_template SET subject=?,body=?,archived=0,version_no=version_no+1 WHERE template_code=?",request.subject(),request.body(),code);
  db.update("INSERT INTO dbo.phase7_template_version(template_code,version_no,subject,body,actor_id) VALUES (?,?,?,?,?)",code,current+1,request.subject(),request.body(),request.actorId());
  db.update("INSERT INTO dbo.phase7_management_audit(action_type,object_code,actor_id) VALUES (?,?,?)","TEMPLATE",code,request.actorId());
  return Map.of("templateCode",code,"status","SAVED");
 }
 @GetMapping("/catalog") public Object catalog(){return java.util.List.of(Map.of("code","LOGIN_SUCCESS","rendered",true),Map.of("code","ACCOUNT_EMAIL","rendered",false),Map.of("code","SECURITY_ALERT","rendered",false),Map.of("code","PASSWORD_EXPIRY","rendered",false),Map.of("code","PASSWORD_RECOVERY","rendered",false),Map.of("code","EMAIL_VERIFICATION","rendered",false),Map.of("code","CUSTOMER_ENQUIRY","rendered",false));}
 public record Archive(Long actorId,Long expectedVersion){}
 @PutMapping("/{code}/archive") @Transactional public Object archive(@PathVariable("code") String code,@RequestBody Archive input){
  if(!writesEnabled||input.actorId()==null)throw new ResponseStatusException(HttpStatus.FORBIDDEN);
  if("LOGIN_SUCCESS".equals(code)||input.expectedVersion()==null)throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Active template protected");
  if(db.update("UPDATE dbo.phase7_template SET archived=1,version_no=version_no+1 WHERE template_code=? AND version_no=? AND archived=0",code,input.expectedVersion())!=1)throw new ResponseStatusException(HttpStatus.CONFLICT);
  db.update("INSERT INTO dbo.phase7_template_version(template_code,version_no,subject,body,actor_id) SELECT template_code,version_no,subject,body,? FROM dbo.phase7_template WHERE template_code=?",input.actorId(),code);
  db.update("INSERT INTO dbo.phase7_management_audit(action_type,object_code,actor_id) VALUES (?,?,?)","TEMPLATE_ARCHIVE",code,input.actorId());return Map.of("status","ARCHIVED");
 }
 public record Template(@NotBlank @Size(max=200) @Pattern(regexp="[^\\r\\n]+") String subject,@NotBlank @Size(max=4000) String body, Long actorId, Long expectedVersion){@Override public String toString(){return "Template[redacted]";}}
}
