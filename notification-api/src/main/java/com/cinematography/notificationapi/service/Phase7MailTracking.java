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
  try{sender.send(mail);}catch(RuntimeException e){record(type,"FAILED",mail);throw e;}record(type,"SMTP_ACCEPTED",mail);
 }
 public void sendFormatted(JavaMailSender sender,SimpleMailMessage mail,String type,String html){
  try{sender.send(mime->{var helper=new org.springframework.mail.javamail.MimeMessageHelper(mime,true,"UTF-8");helper.setFrom(mail.getFrom());helper.setTo(mail.getTo());helper.setSubject(mail.getSubject());if(mail.getReplyTo()!=null)helper.setReplyTo(mail.getReplyTo());helper.setText(mail.getText(),html);});}catch(RuntimeException e){record(type,"FAILED",mail);throw e;}record(type,"SMTP_ACCEPTED",mail);
 }
 private void record(String type,String status,SimpleMailMessage mail){String masked=null;String subject=null;if("LOGIN_SUCCESS".equals(type)){String[] recipients=mail.getTo();if(recipients!=null&&recipients.length==1){String address=recipients[0];int at=address.lastIndexOf('@');if(at>0)masked="***@"+address.substring(at+1);}subject="Successful login";}final String m=masked,su=subject;try{tx.executeWithoutResult(s->db.update("INSERT INTO dbo.phase7_delivery(event_type,delivery_status,recipient_masked,subject_label) VALUES (?,?,?,?)",type,status,m,su));}catch(RuntimeException e){org.slf4j.LoggerFactory.getLogger(getClass()).warn("Notification tracking unavailable");}}
}
