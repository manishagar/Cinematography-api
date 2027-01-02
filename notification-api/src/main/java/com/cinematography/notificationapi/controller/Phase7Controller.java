package com.cinematography.notificationapi.controller;
import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import lombok.RequiredArgsConstructor;
@RestController @RequiredArgsConstructor @Transactional(readOnly=true)
@RequestMapping("/internal/notifications/history")
public class Phase7Controller {
 private final JdbcTemplate db;
 @GetMapping("/audit") public Map<String,Object> audit(@RequestParam(name="page",defaultValue="0") int page){
  if(page<0||page>100000) throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.BAD_REQUEST);
  return Map.of("items",db.queryForList("SELECT audit_id,action_type,object_code,actor_id,CONVERT(varchar(33),created_at,126)+'Z' created_at FROM dbo.phase7_management_audit ORDER BY audit_id DESC OFFSET ? ROWS FETCH NEXT 25 ROWS ONLY",(long)page*25),"total",db.queryForObject("SELECT COUNT_BIG(*) FROM dbo.phase7_management_audit",Long.class));
 }
 @GetMapping public List<Map<String,Object>> history(){return db.queryForList("SELECT TOP (200) delivery_id,event_type,delivery_status,recipient_masked,subject_label,CONVERT(varchar(33),created_at,126)+'Z' created_at FROM dbo.phase7_delivery ORDER BY delivery_id DESC");}
 @GetMapping("/search") public Map<String,Object> search(
   @RequestParam(name="page",defaultValue="0") int page, @RequestParam(name="size",defaultValue="50") int size,
   @RequestParam(name="eventType",required=false) String eventType, @RequestParam(name="status",required=false) String status){
  if(page<0 || size<1 || size>200 || page>100000 || (eventType!=null && !eventType.matches("[A-Z][A-Z0-9_]{0,49}")) || (status!=null && !status.matches("[A-Z_]{1,30}")))
   throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.BAD_REQUEST,"Invalid search parameters");
  String where=" WHERE 1=1"; List<Object> args=new ArrayList<>();
  if(eventType!=null){where+=" AND event_type=?";args.add(eventType);}
  if(status!=null){where+=" AND delivery_status=?";args.add(status);}
  Long total=db.queryForObject("SELECT COUNT_BIG(*) FROM dbo.phase7_delivery"+where,Long.class,args.toArray());
  args.add((long)page*size);args.add(size);
  var items=db.queryForList("SELECT delivery_id,event_type,delivery_status,recipient_masked,subject_label,CONVERT(varchar(33),created_at,126)+'Z' created_at FROM dbo.phase7_delivery"+where+" ORDER BY delivery_id DESC OFFSET ? ROWS FETCH NEXT ? ROWS ONLY",args.toArray());
  return Map.of("items",items,"page",page,"size",size,"total",total);
 }
 @GetMapping("/rules") public List<Map<String,Object>> rules(){return db.queryForList("SELECT rule_code,channel,enabled FROM dbo.phase7_rule ORDER BY 1");}
 @GetMapping("/templates") public List<Map<String,Object>> templates(){return db.queryForList("SELECT template_code,subject,body FROM dbo.phase7_template ORDER BY 1");}

 @GetMapping("/advanced") public Map<String,Object> advanced(@RequestParam("kind") String kind,@RequestParam(name="page",defaultValue="0") int page,@RequestParam(name="q",defaultValue="") String q,@RequestParam(name="from",defaultValue="") String from,@RequestParam(name="to",defaultValue="") String to){
 return advancedRows(kind,page,q,from,to,25);
 }
 @GetMapping("/export") public Map<String,Object> export(@RequestParam("kind") String kind,@RequestParam(name="q",defaultValue="") String q,@RequestParam(name="from",defaultValue="") String from,@RequestParam(name="to",defaultValue="") String to){return advancedRows(kind,0,q,from,to,5001);}
 private Map<String,Object> advancedRows(String kind,int page,String q,String from,String to,int size){
 if(!Set.of("history","audit","queue").contains(kind)||page<0||page>100000||q.length()>100)throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.BAD_REQUEST);
 String table=switch(kind){case "history"->"phase7_delivery";case "audit"->"phase7_management_audit";default->"phase7_queue";};
 String id=switch(kind){case "history"->"delivery_id";case "audit"->"audit_id";default->"queue_id";};
 String fields=switch(kind){case "history"->"delivery_id,event_type,delivery_status,recipient_masked,subject_label";case "audit"->"audit_id,action_type,object_code,actor_id";default->"queue_id,request_id,event_type,status,attempts,CONVERT(varchar(33),due_at,126)+'Z' due_at,CONVERT(varchar(33),updated_at,126)+'Z' updated_at";};
 String search=switch(kind){case "history"->"CONCAT(delivery_id,' ',event_type,' ',delivery_status,' ',recipient_masked,' ',subject_label)";case "audit"->"CONCAT(audit_id,' ',action_type,' ',object_code,' ',actor_id)";default->"CONCAT(queue_id,' ',request_id,' ',event_type,' ',status)";};
 String where=" WHERE CHARINDEX(LOWER(?),LOWER("+search+"))>0"; List<Object> args=new ArrayList<>();args.add(q.isEmpty()?" ":q);
 try{if(!from.isEmpty()){where+=" AND created_at>=?";args.add(java.time.LocalDate.parse(from).atStartOfDay().minusMinutes(330));}if(!to.isEmpty()){where+=" AND created_at<?";args.add(java.time.LocalDate.parse(to).plusDays(1).atStartOfDay().minusMinutes(330));}}catch(java.time.DateTimeException e){throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.BAD_REQUEST);}
 String source=" FROM dbo."+table+where; Long total=db.queryForObject("SELECT COUNT_BIG(*)"+source,Long.class,args.toArray());args.add((long)page*size);args.add(size);
 return Map.of("total",total,"items",db.queryForList("SELECT "+fields+",CONVERT(varchar(33),created_at,126)+'Z' created_at"+source+" ORDER BY "+id+" DESC OFFSET ? ROWS FETCH NEXT ? ROWS ONLY",args.toArray()));
 }
 @GetMapping("/trends") public Object trends(){return db.queryForList("SELECT CONVERT(varchar(10),DATEADD(minute,330,created_at),23) day,delivery_status status,COUNT_BIG(*) total FROM dbo.phase7_delivery WHERE created_at>=DATEADD(minute,-330,CONVERT(datetime2,CONVERT(date,DATEADD(day,-6,DATEADD(minute,330,SYSUTCDATETIME()))))) GROUP BY CONVERT(varchar(10),DATEADD(minute,330,created_at),23),delivery_status ORDER BY day,status");}
}