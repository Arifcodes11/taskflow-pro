package com.taskflow.service;
import com.taskflow.model.EmailOutbox; import com.taskflow.notify.RetryPolicy; import com.taskflow.repository.EmailOutboxRepository;
import org.slf4j.*; import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage; import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import java.time.Instant; import java.time.temporal.ChronoUnit; import java.util.List;
/**
 * Email queue worker: drains the transactional outbox with exponential backoff (taskflow-notify
 * RetryPolicy). With SMTP configured it sends real mail; without, demo mode logs and marks SENT.
 */
@Component
public class OutboxWorker{
 private static final Logger log=LoggerFactory.getLogger(OutboxWorker.class);
 private final EmailOutboxRepository outbox; private final ObjectProvider<JavaMailSender> mailSender;
 private final String smtpHost; private final String from; private final RetryPolicy retry=RetryPolicy.defaults();
 public OutboxWorker(EmailOutboxRepository o,ObjectProvider<JavaMailSender> m,
                     @Value("${taskflow.smtp-host:}") String smtpHost,@Value("${taskflow.email-from}") String from){
   outbox=o;mailSender=m;this.smtpHost=smtpHost;this.from=from; }
 @Scheduled(fixedDelayString="${taskflow.outbox-delay-ms:15000}")
 @Transactional
 public void drain(){
   List<EmailOutbox> due=outbox.findTop50ByStatusAndNextAttemptAtLessThanEqualOrderByCreatedAtAsc("PENDING",Instant.now());
   for(EmailOutbox mail:due){
     try{
       if(smtpHost!=null && !smtpHost.isBlank() && mailSender.getIfAvailable()!=null){
         SimpleMailMessage msg=new SimpleMailMessage();
         msg.setFrom(from); msg.setTo(mail.getRecipient()); msg.setSubject(mail.getSubject()); msg.setText(mail.getBody());
         mailSender.getObject().send(msg);
       }else{
         log.info("[email demo-mode] to={} subject={}",mail.getRecipient(),mail.getSubject());
       }
       mail.setStatus("SENT"); mail.setSentAt(Instant.now()); mail.setAttempts(mail.getAttempts()+1);
     }catch(Exception e){
       int attempts=mail.getAttempts()+1; mail.setAttempts(attempts);
       if(retry.shouldRetry(attempts)){
         mail.setNextAttemptAt(Instant.now().plus(retry.delayMillis(attempts),ChronoUnit.MILLIS));
       }else{ mail.setStatus("FAILED"); log.warn("Email to {} failed permanently: {}",mail.getRecipient(),e.getMessage()); }
     }
     outbox.save(mail);
   }
 }
}
