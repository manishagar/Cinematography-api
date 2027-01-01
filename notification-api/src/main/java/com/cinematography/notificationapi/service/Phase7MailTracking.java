package com.cinematography.notificationapi.service;
import org.springframework.stereotype.Service;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
@Service
public class Phase7MailTracking {
 private final JdbcTemplate db; private final TransactionTemplate tx;
 public Phase7MailTracking(JdbcTemplate db,PlatformTransactionManager manager){this.db=db;tx=new TransactionTemplate(manager);tx.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);}
 public void send(JavaMailSender sender,SimpleMailMessage mail,String type){
  try{sender.send(mail);}catch(RuntimeException e){record(type,"FAILED");throw e;}record(type,"SMTP_ACCEPTED");
 }
 private void record(String type,String status){try{tx.executeWithoutResult(s->db.update("INSERT INTO dbo.phase7_delivery(event_type,delivery_status) VALUES (?,?)",type,status));}catch(RuntimeException e){org.slf4j.LoggerFactory.getLogger(getClass()).warn("Notification tracking unavailable");}}
}
