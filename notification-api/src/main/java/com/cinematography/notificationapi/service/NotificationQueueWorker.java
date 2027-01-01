package com.cinematography.notificationapi.service;
import com.cinematography.notificationapi.controller.InternalNotificationController;
import com.cinematography.notificationapi.dto.EmailNotificationRequest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import java.util.*;
@Service
public class NotificationQueueWorker {
 private final JdbcTemplate db; private final InternalNotificationController delivery;
 public NotificationQueueWorker(JdbcTemplate db,InternalNotificationController delivery){this.db=db;this.delivery=delivery;}
 public void process(){
  db.update("UPDATE dbo.phase7_queue SET status='EXPIRED',recipient=NULL,subject=NULL,body=NULL,reply_to=NULL,updated_at=SYSUTCDATETIME() WHERE status='PENDING' AND due_at<DATEADD(hour,-1,SYSUTCDATETIME())");
  var rows=db.queryForList(";WITH next_job AS (SELECT TOP (1) * FROM dbo.phase7_queue WITH (UPDLOCK,READPAST,READCOMMITTEDLOCK) WHERE status='PENDING' AND due_at<=SYSUTCDATETIME() ORDER BY due_at,queue_id) UPDATE next_job SET status='SENDING',attempts=attempts+1,updated_at=SYSUTCDATETIME() OUTPUT inserted.queue_id,inserted.recipient,inserted.subject,inserted.body,inserted.reply_to,inserted.event_type");
  if(rows.isEmpty())return; var r=rows.getFirst(); long id=((Number)r.get("queue_id")).longValue(); String result;
  try{result=delivery.send(new EmailNotificationRequest((String)r.get("recipient"),(String)r.get("subject"),(String)r.get("body"),(String)r.get("event_type"),(String)r.get("reply_to"))).get("status");if(!Set.of("SMTP_ACCEPTED","SKIPPED").contains(result))result="UNKNOWN";}
  catch(RuntimeException ex){result="UNKNOWN";}
  db.update("UPDATE dbo.phase7_queue SET status=?,recipient=NULL,subject=NULL,body=NULL,reply_to=NULL,updated_at=SYSUTCDATETIME() WHERE queue_id=? AND status='SENDING'",result,id);
 }
}
