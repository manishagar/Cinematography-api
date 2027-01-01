package com.cinematography.adminapi.cinematography.controller;
import java.util.*;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.web.server.ResponseStatusException;
import com.cinematography.adminapi.cinematography.service.*;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
@RestController @RequiredArgsConstructor @Transactional
@RequestMapping("/admin/users/admin/operations/notifications")
public class Phase7Controller {
 private final NotificationApiClient client; private final AuthenticationSettingsAccessService access;
 @Value("${app.notification.management-writes-enabled:false}") private boolean writes;
 @GetMapping("/statistics") public Object statistics(@RequestHeader("Authorization") String bearer){access.read(bearer);return client.management("operations/statistics",null);}
 @GetMapping("/retry-diagnostics") public Object retryDiagnostics(@RequestHeader("Authorization") String bearer){access.read(bearer);return client.management("operations/retry-diagnostics",null);}
 @GetMapping("/readiness") public Object readiness(@RequestHeader("Authorization") String bearer){access.read(bearer);return client.management("operations/readiness",null);}
 @GetMapping("/queue") public Object queue(@RequestHeader("Authorization") String bearer,@RequestParam(name="page",defaultValue="0") int page){access.read(bearer);if(page<0||page>100000)throw new ResponseStatusException(HttpStatus.BAD_REQUEST);return client.management("queue/list?page="+page,null);}
 @GetMapping("/audit") public Object audit(@RequestHeader("Authorization") String bearer,@RequestParam(name="page",defaultValue="0") int page){access.read(bearer);if(page<0||page>100000)throw new ResponseStatusException(HttpStatus.BAD_REQUEST);return client.management("history/audit?page="+page,null);}
 @GetMapping public Object history(@RequestHeader("Authorization") String bearer){access.read(bearer);return client.management("history",null);}
 @GetMapping("/search") public Object search(@RequestHeader("Authorization") String bearer,@RequestParam(name="page",defaultValue="0") int page,@RequestParam(name="size",defaultValue="50") int size,@RequestParam(name="eventType",required=false) String eventType,@RequestParam(name="status",required=false) String status){access.read(bearer);if(page<0||page>100000||size<1||size>200||(eventType!=null&&!eventType.matches("[A-Z][A-Z0-9_]{0,49}"))||(status!=null&&!status.matches("[A-Z_]{1,30}")))throw new ResponseStatusException(HttpStatus.BAD_REQUEST);return client.management("history/search?page="+page+"&size="+size+(eventType==null?"":"&eventType="+eventType)+(status==null?"":"&status="+status),null);}
 @GetMapping("/rules") public Object rules(@RequestHeader("Authorization") String bearer){access.read(bearer);return client.management("rules",null);}
 @GetMapping("/templates") public Object templates(@RequestHeader("Authorization") String bearer){access.read(bearer);return client.management("templates",null);}
 @GetMapping("/capabilities") public Object capabilities(@RequestHeader("Authorization") String bearer){access.read(bearer);return Map.of("editing",writes&&access.writesEnabled());}
 public record QueueAction(String currentPassword){@Override public String toString(){return "QueueAction[redacted]";}}
 @PutMapping("/queue/{id}/{action}") @Transactional(noRollbackFor=AuthenticationSettingsException.ReauthenticationFailed.class) public Object queueAction(@RequestHeader("Authorization") String bearer,@PathVariable("id") UUID id,@PathVariable("action") String action,@RequestBody QueueAction input,HttpServletRequest request){if(!writes)throw new ResponseStatusException(HttpStatus.FORBIDDEN);if(!Set.of("cancel","reconcile").contains(action))throw new ResponseStatusException(HttpStatus.BAD_REQUEST);var actor=access.write(bearer,input.currentPassword(),request);return client.management("queue/"+id+"/"+action,Map.of("actorId",actor.id()));}
 private void check(String code){if(!writes)throw new ResponseStatusException(HttpStatus.FORBIDDEN);if(!code.matches("[A-Z][A-Z0-9_]{0,49}"))throw new ResponseStatusException(HttpStatus.BAD_REQUEST);}
 @GetMapping("/templates/{code}/versions") public Object versions(@RequestHeader("Authorization") String bearer,@PathVariable("code") String code){access.read(bearer);if(!code.matches("[A-Z][A-Z0-9_]{0,49}"))throw new ResponseStatusException(HttpStatus.BAD_REQUEST);return client.management("templates/"+code+"/versions",null);}
 public record Template(String subject,String body,String currentPassword,Long expectedVersion){@Override public String toString(){return "Template[redacted]";}}
 public record Rule(Boolean enabled,String currentPassword){@Override public String toString(){return "Rule[redacted]";}}
 @PutMapping("/templates/{code}") @Transactional(noRollbackFor=AuthenticationSettingsException.ReauthenticationFailed.class) public Object template(@RequestHeader("Authorization") String bearer,@PathVariable("code") String code,@RequestBody Template input,HttpServletRequest request){check(code);if(input.subject()==null||input.body()==null||input.expectedVersion()==null)throw new ResponseStatusException(HttpStatus.BAD_REQUEST);var actor=access.write(bearer,input.currentPassword(),request);return client.management("templates/"+code,Map.of("subject",input.subject(),"body",input.body(),"expectedVersion",input.expectedVersion(),"actorId",actor.id()));}
 @PutMapping("/rules/{code}") @Transactional(noRollbackFor=AuthenticationSettingsException.ReauthenticationFailed.class) public Object rule(@RequestHeader("Authorization") String bearer,@PathVariable("code") String code,@RequestBody Rule input,HttpServletRequest request){check(code);if(input.enabled()==null)throw new ResponseStatusException(HttpStatus.BAD_REQUEST);var actor=access.write(bearer,input.currentPassword(),request);return client.management("rules/"+code,Map.of("enabled",input.enabled(),"actorId",actor.id()));}
}
