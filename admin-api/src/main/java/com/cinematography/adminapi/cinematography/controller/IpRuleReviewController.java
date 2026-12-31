package com.cinematography.adminapi.cinematography.controller;
import com.cinematography.adminapi.cinematography.service.AuthenticationSettingsAccessService;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.*;
import lombok.RequiredArgsConstructor;
import java.util.*;
@RestController @RequiredArgsConstructor
@RequestMapping("/admin/users/admin/authentication/ip-rules")
public class IpRuleReviewController {
 private final JdbcTemplate db;
 private final com.cinematography.adminapi.cinematography.service.IpAccessPolicyService policy;
 private final AuthenticationSettingsAccessService access;
 @GetMapping @Transactional(readOnly=true)
 public ResponseEntity<List<Map<String,Object>>> rules(@RequestHeader("Authorization") String bearer) {
  access.read(bearer);
  return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(db.queryForList("SELECT TOP (200) rule_id,rule_version,rule_name,rule_type,ip_address,prefix_length,active,starts_at,ends_at FROM dbo.authentication_ip_rules WHERE settings_id=1 ORDER BY rule_id"));
 }
 @GetMapping("/preview") @Transactional(readOnly=true)
 public ResponseEntity<Map<String,Object>> preview(@RequestHeader("Authorization") String bearer,@RequestParam(name = "ip") String ip) {
  access.read(bearer);
  if(ip.length()>45 || !ip.matches("[0-9a-fA-F:.]+") || (!ip.contains(":") && !ip.matches("[0-9]{1,3}(\\.[0-9]{1,3}){3}"))) throw new org.springframework.web.server.ResponseStatusException(HttpStatus.BAD_REQUEST,"Invalid IP literal");
  try {
   byte[] address=java.net.InetAddress.getByName(ip).getAddress();
   var decision=policy.diagnose(address);
   return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(Map.of("ip",ip,"allowedByRules",decision.allowedByRules(),"simulation",true,"mode",decision.mode(),"policyEnabled",decision.policyEnabled(),"reason",decision.reason(),"matchingAllowRules",decision.matchingAllowRules(),"matchingBlockRules",decision.matchingBlockRules()));
  } catch(java.net.UnknownHostException ex){throw new org.springframework.web.server.ResponseStatusException(HttpStatus.BAD_REQUEST,"Invalid IP literal");}
 }
 @org.springframework.beans.factory.annotation.Value("${app.authentication.policy-editing.ip-rule-management:false}") private boolean editing;
 @GetMapping("/capabilities") @Transactional(readOnly=true)
 public Map<String,Boolean> capabilities(@RequestHeader("Authorization") String bearer){access.read(bearer);return Map.of("editing",editing && access.writesEnabled());}
 public record RuleInput(String name,String type,String ip,Integer prefix,String reason,String currentPassword){}
 public record DisableInput(Long version,String reason,String currentPassword){}
 private void check(boolean valid){if(!valid)throw new org.springframework.web.server.ResponseStatusException(HttpStatus.BAD_REQUEST,"Invalid rule input");}
 private void lockPolicy(){
  db.queryForObject("SELECT settings_id FROM dbo.authentication_settings WITH (UPDLOCK,HOLDLOCK) WHERE settings_id=1",Long.class);
 }
 private void protectActor(AuthenticationSettingsAccessService.Actor actor){
  try {
   String ip=actor.ipAddress();
   check(ip!=null && ip.matches("[0-9a-fA-F:.]+") && (ip.contains(":") || ip.matches("[0-9]{1,3}(\\.[0-9]{1,3}){3}")));
   var decision=policy.diagnose(java.net.InetAddress.getByName(ip).getAddress());
   if(decision.policyEnabled() && !decision.allowedByRules()) throw new org.springframework.web.server.ResponseStatusException(HttpStatus.CONFLICT,"Rule change would block your current IP");
  } catch(java.net.UnknownHostException e){throw new org.springframework.web.server.ResponseStatusException(HttpStatus.BAD_REQUEST,"Invalid trusted IP");}
 }
 private void enabled(){if(!editing)throw new org.springframework.web.server.ResponseStatusException(HttpStatus.FORBIDDEN,"IP rule editing disabled");}
 @PostMapping @Transactional(noRollbackFor=com.cinematography.adminapi.cinematography.service.AuthenticationSettingsException.ReauthenticationFailed.class)
 public ResponseEntity<Void> create(@RequestHeader("Authorization") String bearer,@RequestBody RuleInput input,jakarta.servlet.http.HttpServletRequest request){
  enabled();check(input.name()!=null&&!input.name().isBlank()&&input.name().length()<=100&&Set.of("ALLOW","BLOCK").contains(Objects.toString(input.type(),""))&&input.reason()!=null&&!input.reason().isBlank()&&input.reason().length()<=500&&input.ip()!=null&&input.ip().length()<=45&&input.ip().matches("[0-9a-fA-F:.]+")&&(input.ip().contains(":")||input.ip().matches("[0-9]{1,3}(\\.[0-9]{1,3}){3}")));
  byte[] network;try{network=java.net.InetAddress.getByName(input.ip()).getAddress();}catch(java.net.UnknownHostException e){throw new org.springframework.web.server.ResponseStatusException(HttpStatus.BAD_REQUEST,"Invalid IP");}
  check(input.prefix()!=null&&input.prefix()>=0&&input.prefix()<=network.length*8);
  for(int i=input.prefix();i<network.length*8;i++)network[i/8]&=(byte)~(1<<(7-i%8));
  var actor=access.write(bearer,input.currentPassword(),request);
  lockPolicy();
  db.update("INSERT INTO dbo.authentication_ip_rules(settings_id,rule_name,rule_type,ip_version,ip_address,network_address,prefix_length,change_reason,created_by,modified_by) VALUES(1,?,?,?,?,?,?,?,?,?)",input.name().strip(),input.type(),network.length==4?4:6,input.ip(),network,input.prefix(),input.reason().strip(),actor.username(),actor.username());
  protectActor(actor);
  return ResponseEntity.status(HttpStatus.CREATED).build();
 }
 public record UpdateInput(Long version,String name,String type,String ip,Integer prefix,String reason,String currentPassword){}
 @PutMapping("/{id}") @Transactional(noRollbackFor=com.cinematography.adminapi.cinematography.service.AuthenticationSettingsException.ReauthenticationFailed.class)
 public ResponseEntity<Void> update(@RequestHeader("Authorization") String bearer,@PathVariable long id,@RequestBody UpdateInput input,jakarta.servlet.http.HttpServletRequest request){
  enabled();check(input.version()!=null);check(input.name()!=null&&!input.name().isBlank()&&input.name().length()<=100&&Set.of("ALLOW","BLOCK").contains(Objects.toString(input.type(),""))&&input.reason()!=null&&!input.reason().isBlank()&&input.reason().length()<=500&&input.ip()!=null&&input.ip().length()<=45&&input.ip().matches("[0-9a-fA-F:.]+")&&(input.ip().contains(":")||input.ip().matches("[0-9]{1,3}(\\.[0-9]{1,3}){3}")));
  byte[] network;try{network=java.net.InetAddress.getByName(input.ip()).getAddress();}catch(java.net.UnknownHostException e){throw new org.springframework.web.server.ResponseStatusException(HttpStatus.BAD_REQUEST,"Invalid IP");}
  check(input.prefix()!=null&&input.prefix()>=0&&input.prefix()<=network.length*8);
  for(int i=input.prefix();i<network.length*8;i++)network[i/8]&=(byte)~(1<<(7-i%8));
  var actor=access.write(bearer,input.currentPassword(),request);
  lockPolicy();
  if(db.update("UPDATE dbo.authentication_ip_rules SET rule_name=?,rule_type=?,ip_version=?,ip_address=?,network_address=?,prefix_length=?,change_reason=?,modified_by=?,modified_at=SYSUTCDATETIME(),rule_version=rule_version+1 WHERE settings_id=1 AND rule_id=? AND rule_version=? AND active=1",input.name().strip(),input.type(),network.length==4?4:6,input.ip(),network,input.prefix(),input.reason().strip(),actor.username(),id,input.version())!=1)throw new org.springframework.web.server.ResponseStatusException(HttpStatus.CONFLICT,"Rule changed or inactive");
  protectActor(actor);
  return ResponseEntity.noContent().build();
 }
 @PostMapping("/{id}/deactivate") @Transactional(noRollbackFor=com.cinematography.adminapi.cinematography.service.AuthenticationSettingsException.ReauthenticationFailed.class)
 public ResponseEntity<Void> deactivate(@RequestHeader("Authorization") String bearer,@PathVariable long id,@RequestBody DisableInput input,jakarta.servlet.http.HttpServletRequest request){
  enabled();check(input.version()!=null&&input.reason()!=null&&!input.reason().isBlank()&&input.reason().length()<=500);
  var actor=access.write(bearer,input.currentPassword(),request);
  lockPolicy();
  if(db.update("UPDATE dbo.authentication_ip_rules SET active=0,rule_version=rule_version+1,change_reason=?,modified_by=?,modified_at=SYSUTCDATETIME() WHERE settings_id=1 AND rule_id=? AND rule_version=? AND active=1",input.reason().strip(),actor.username(),id,input.version())!=1)throw new org.springframework.web.server.ResponseStatusException(HttpStatus.CONFLICT,"Rule changed or inactive");
  protectActor(actor);
  return ResponseEntity.noContent().build();
 }
}
