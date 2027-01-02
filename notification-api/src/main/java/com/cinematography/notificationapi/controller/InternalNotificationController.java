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
  if(enforcement && "LOGIN_SUCCESS".equals(request.eventType())) {
   String domain=request.recipient().substring(request.recipient().lastIndexOf('@')+1);
   var conditions=db.query("SELECT priority,recipient_domain,decision FROM dbo.phase7_rule_condition WHERE rule_code='LOGIN_SUCCESS'",(rs,i)->new com.cinematography.notificationapi.service.NotificationRuleDecision.Condition(rs.getInt(1),rs.getString(2),rs.getString(3)));
   var decision=com.cinematography.notificationapi.service.NotificationRuleDecision.decide(request.eventType(),domain,conditions);
   boolean skip=decision.isPresent()?"SKIP".equals(decision.get()):Boolean.FALSE.equals(db.queryForObject("SELECT COALESCE((SELECT enabled FROM dbo.phase7_rule WHERE rule_code='LOGIN_SUCCESS' AND channel='EMAIL' AND (recipient_domain='' OR LOWER(recipient_domain)=LOWER(?))),CAST(1 AS bit))",Boolean.class,domain));
   if(skip){db.update("INSERT INTO dbo.phase7_delivery(event_type,delivery_status) VALUES (?,?)",request.eventType(),"SKIPPED");return Map.of("status","SKIPPED");}
  }
  var mail=new SimpleMailMessage(); mail.setFrom(from);mail.setTo(request.recipient());mail.setSubject(request.subject());mail.setText(request.body());
  String formattedHtml=null;
  if(rendering && "LOGIN_SUCCESS".equals(request.eventType())) {
   var templates=db.queryForList("SELECT subject,body FROM dbo.phase7_template WHERE template_code=? AND archived=0",request.eventType());
   if(!templates.isEmpty()) {var t=templates.getFirst();String subject=(String)t.get("subject");String body=(String)t.get("body");
    if(body.contains("{{originalBody}}") && !subject.contains("\r") && !subject.contains("\n")){mail.setSubject(subject);if(body.startsWith("[FORMATTED]\n")){
      String source=body.substring(12);
      formattedHtml=com.cinematography.notificationapi.service.SafeTemplateFormat.html(source,request.body());
      mail.setText(com.cinematography.notificationapi.service.SafeTemplateFormat.plain(source,request.body()));
    }else mail.setText(body.replace("{{originalBody}}",request.body()));}
   }
  }
  if(request.replyTo()!=null) mail.setReplyTo(request.replyTo());
  try {if(formattedHtml==null)tracking.send(sender,mail,request.eventType());else tracking.sendFormatted(sender,mail,request.eventType(),formattedHtml);} catch(MailException ex){throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,"SMTP delivery failed");}
  return Map.of("status","SMTP_ACCEPTED");
 }
}
