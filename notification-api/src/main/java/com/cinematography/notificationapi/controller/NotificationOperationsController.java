package com.cinematography.notificationapi.controller;
import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;
@RestController
@RequestMapping("/internal/notifications/operations")
public class NotificationOperationsController {
 private final JdbcTemplate db;
 public NotificationOperationsController(JdbcTemplate db){this.db=db;}
 @GetMapping("/statistics") public Map<String,Object> statistics(){return Map.of("queue",db.queryForList("SELECT status,COUNT_BIG(*) AS total FROM dbo.phase7_queue GROUP BY status"),"delivery",db.queryForList("SELECT delivery_status AS status,COUNT_BIG(*) AS total FROM dbo.phase7_delivery GROUP BY delivery_status"));}
 @GetMapping("/retry-diagnostics") public Map<String,Object> retryDiagnostics(){return Map.of("unknown",db.queryForObject("SELECT COUNT_BIG(*) FROM dbo.phase7_queue WHERE status='UNKNOWN'",Long.class),"staleSending",db.queryForObject("SELECT COUNT_BIG(*) FROM dbo.phase7_queue WHERE status='SENDING' AND updated_at<DATEADD(minute,-15,SYSUTCDATETIME())",Long.class),"automaticResend",false);}
 @Value("${app.notification.queue-enabled:false}") private boolean queueEnabled;
 @Value("${app.notification.queue-worker-enabled:false}") private boolean workerEnabled;
 @Value("${app.notification.management-writes-enabled:false}") private boolean writes;
 @GetMapping("/readiness") public Map<String,Object> readiness(){
  Map<String,Boolean> tables=new LinkedHashMap<>();
  for(String name:List.of("phase7_delivery","phase7_template","phase7_rule","phase7_management_audit","phase7_queue")){
   tables.put(name,Boolean.TRUE.equals(db.queryForObject("SELECT CAST(CASE WHEN OBJECT_ID(?, 'U') IS NULL THEN 0 ELSE 1 END AS bit)",Boolean.class,"dbo."+name)));
  }
  return Map.of("tables",tables,"schemaReady",!tables.containsValue(false),"queueEnabled",queueEnabled,"workerEnabled",workerEnabled,"managementWrites",writes,"configurationReady",!workerEnabled||queueEnabled);
 }
}
