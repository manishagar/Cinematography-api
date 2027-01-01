package com.cinematography.notificationapi.controller;
import com.cinematography.notificationapi.dto.EmailNotificationRequest;
import com.cinematography.notificationapi.service.Phase7MailTracking;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import java.util.Map;
@RestController
@RequestMapping("/internal/notifications")
public class InternalNotificationController {
 @org.springframework.beans.factory.annotation.Autowired private org.springframework.jdbc.core.JdbcTemplate db;
 @Value("${app.notification.template-rendering-enabled:false}") private boolean rendering;
 @Value("${app.notification.rule-enforcement-enabled:false}") private boolean enforcement;
 private final JavaMailSender sender; private final Phase7MailTracking tracking; private final String from;
 public InternalNotificationController(JavaMailSender sender, Phase7MailTracking tracking,@Value("${app.mail.from}") String from){this.sender=sender;this.tracking=tracking;this.from=from;}
 @PostMapping("/email") public Map<String,String> send(@Valid @RequestBody EmailNotificationRequest request){
  if(enforcement && "LOGIN_SUCCESS".equals(request.eventType()) && Boolean.FALSE.equals(db.queryForObject("SELECT COALESCE((SELECT enabled FROM dbo.phase7_rule WHERE rule_code='LOGIN_SUCCESS' AND channel='EMAIL'),CAST(1 AS bit))",Boolean.class))) {
   db.update("INSERT INTO dbo.phase7_delivery(event_type,delivery_status) VALUES (?,?)",request.eventType(),"SKIPPED");return Map.of("status","SKIPPED");
  }
  var mail=new SimpleMailMessage(); mail.setFrom(from);mail.setTo(request.recipient());mail.setSubject(request.subject());mail.setText(request.body());
  if(rendering && "LOGIN_SUCCESS".equals(request.eventType())) {
   var templates=db.queryForList("SELECT subject,body FROM dbo.phase7_template WHERE template_code=?",request.eventType());
   if(!templates.isEmpty()) {var t=templates.getFirst();String subject=(String)t.get("subject");String body=(String)t.get("body");
    if(body.contains("{{originalBody}}") && !subject.contains("\r") && !subject.contains("\n")){mail.setSubject(subject);mail.setText(body.replace("{{originalBody}}",request.body()));}
   }
  }
  if(request.replyTo()!=null) mail.setReplyTo(request.replyTo());
  try {tracking.send(sender,mail,request.eventType());} catch(MailException ex){throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,"SMTP delivery failed");}
  return Map.of("status","SMTP_ACCEPTED");
 }
}
