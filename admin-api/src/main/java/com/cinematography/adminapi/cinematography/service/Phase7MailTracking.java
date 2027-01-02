package com.cinematography.adminapi.cinematography.service;
import org.springframework.stereotype.Service;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
@Service
public class Phase7MailTracking {
 @org.springframework.beans.factory.annotation.Value("${app.notification.require-remote:false}") private boolean requireRemote;
 @jakarta.annotation.PostConstruct void validateMode(){if(requireRemote && !notificationClient.isEnabled()) throw new IllegalStateException("Remote notification delivery is required");}
 private final NotificationApiClient notificationClient; private final JdbcTemplate db; private final TransactionTemplate tx;
 public Phase7MailTracking(JdbcTemplate db,PlatformTransactionManager manager,NotificationApiClient notificationClient){this.notificationClient=notificationClient;this.db=db;tx=new TransactionTemplate(manager);tx.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);}
 public void send(JavaMailSender sender,SimpleMailMessage mail,String type){
  send(sender,mail,type,java.util.UUID.randomUUID());
 }
 public void send(JavaMailSender sender,SimpleMailMessage mail,String type,java.util.UUID requestId){
  if(notificationClient.isEnabled()){notificationClient.send(mail,type,requestId);return;}
  try{sender.send(mail);}catch(RuntimeException e){record(type,"FAILED");throw e;}record(type,"SMTP_ACCEPTED");
 }
 private void record(String type,String status){try{tx.executeWithoutResult(s->db.update("INSERT INTO dbo.phase7_delivery(event_type,delivery_status) VALUES (?,?)",type,status));}catch(RuntimeException e){org.slf4j.LoggerFactory.getLogger(getClass()).warn("Notification tracking unavailable");}}
}
