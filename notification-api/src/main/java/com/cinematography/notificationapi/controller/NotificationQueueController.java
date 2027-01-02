package com.cinematography.notificationapi.controller;
import com.cinematography.notificationapi.dto.EmailNotificationRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.util.*;
import java.time.*;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
@RestController
@RequestMapping("/internal/notifications/queue")
public class NotificationQueueController {
 private final JdbcTemplate db;
 @Value("${app.notification.management-writes-enabled:false}") private boolean writes;
 @Value("${app.notification.queue-worker-enabled:false}") private boolean workerEnabled;
 public record Action(Long actorId){}
 @PutMapping("/{id}/cancel") @org.springframework.transaction.annotation.Transactional public Map<String,String> cancel(@PathVariable("id") UUID id,@RequestBody Action action){return transition(id,action,"PENDING","EXPIRED","QUEUE_CANCEL");}
 @PutMapping("/{id}/reconcile") @org.springframework.transaction.annotation.Transactional public Map<String,String> reconcile(@PathVariable("id") UUID id,@RequestBody Action action){if(workerEnabled)throw new ResponseStatusException(HttpStatus.CONFLICT,"Stop all queue workers first");return transition(id,action,"SENDING","UNKNOWN","QUEUE_RECONCILE");}
 private Map<String,String> transition(UUID id,Action action,String before,String after,String audit){
  if(!writes||action.actorId()==null)throw new ResponseStatusException(HttpStatus.FORBIDDEN);
  int count=db.update("UPDATE dbo.phase7_queue SET status=?,recipient=NULL,subject=NULL,body=NULL,reply_to=NULL,updated_at=SYSUTCDATETIME() WHERE request_id=? AND status=?",after,id.toString(),before);
  if(count!=1)throw new ResponseStatusException(HttpStatus.CONFLICT);
  db.update("INSERT INTO dbo.phase7_management_audit(action_type,object_code,actor_id) VALUES (?,?,?)",audit,id.toString(),action.actorId());return Map.of("status",after);
 }

 @Value("${app.notification.queue-enabled:false}") private boolean enabled;
 public NotificationQueueController(JdbcTemplate db){this.db=db;}
 public record Request(@NotNull UUID requestId,@NotNull @Valid EmailNotificationRequest email,Instant dueAt){@Override public String toString(){return "QueueRequest[redacted]";}}
 @PostMapping @ResponseStatus(HttpStatus.ACCEPTED)
 @org.springframework.transaction.annotation.Transactional
 public Map<String,Object> enqueue(@Valid @RequestBody Request request){
  if(!enabled)throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE);
  var e=request.email();
  if(!"LOGIN_SUCCESS".equals(e.eventType()))throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Event not eligible for queue");
  Instant now=Instant.now(), due=request.dueAt()==null?now:request.dueAt();
  if(due.isAfter(now.plus(Duration.ofHours(24))))throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Schedule exceeds 24 hours");
  int seen=db.queryForObject("SELECT COUNT(*) FROM dbo.phase7_request_ledger WITH (UPDLOCK,HOLDLOCK) WHERE request_id=?",Integer.class,request.requestId().toString());
  if(seen!=0)throw new ResponseStatusException(HttpStatus.CONFLICT,"Request ID already exists");
  db.update("INSERT INTO dbo.phase7_request_ledger(request_id) VALUES (?)",request.requestId().toString());
  try{db.update("INSERT INTO dbo.phase7_queue(request_id,recipient,subject,body,reply_to,event_type,due_at) VALUES (?,?,?,?,?,?,?)",request.requestId().toString(),e.recipient(),e.subject(),e.body(),e.replyTo(),e.eventType(),LocalDateTime.ofInstant(due, ZoneOffset.UTC));}
  catch(DuplicateKeyException ex){throw new ResponseStatusException(HttpStatus.CONFLICT,"Request ID already exists; query its status before taking further action");}
  return Map.of("requestId",request.requestId(),"status","QUEUED");
 }
 @GetMapping("/list") public Map<String,Object> list(@RequestParam(name="page",defaultValue="0") int page){
  if(page<0||page>100000)throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
  return Map.of("items",db.queryForList("SELECT queue_id,CONVERT(varchar(36),request_id) request_id,event_type,status,attempts,CONVERT(varchar(33),due_at,126)+'Z' due_at,CONVERT(varchar(33),updated_at,126)+'Z' updated_at FROM dbo.phase7_queue ORDER BY queue_id DESC OFFSET ? ROWS FETCH NEXT 25 ROWS ONLY",(long)page*25),"total",db.queryForObject("SELECT COUNT_BIG(*) FROM dbo.phase7_queue",Long.class));
 }
 @GetMapping("/{id}") public Map<String,Object> status(@PathVariable("id") UUID id){var rows=db.queryForList("SELECT request_id,status,attempts,event_type FROM dbo.phase7_queue WHERE request_id=?",id.toString());if(rows.isEmpty()){
  Integer seen=db.queryForObject("SELECT COUNT(*) FROM dbo.phase7_request_ledger WHERE request_id=?",Integer.class,id.toString());
  if(seen!=null && seen>0)return Map.of("request_id",id.toString(),"status","RETAINED_ID_ONLY");
  throw new ResponseStatusException(HttpStatus.NOT_FOUND);
 }return rows.getFirst();}
}
