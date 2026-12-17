package com.taskflow.service;
import com.taskflow.model.*; import com.taskflow.notify.EmailMessage; import com.taskflow.repository.*;
import org.springframework.stereotype.Service;
/** In-app notifications + email via the transactional outbox (same DB transaction as the change). */
@Service
public class NotifyService{
 private final NotificationRepository notifications; private final EmailOutboxRepository outbox;
 public NotifyService(NotificationRepository n,EmailOutboxRepository o){notifications=n;outbox=o;}
 public void notify(User user,String title,String body){
   if(user!=null) notifications.save(new Notification(user,title,body));
 }
 public void queueEmail(EmailMessage msg,String type){
   outbox.save(new EmailOutbox(msg.to(),msg.subject(),msg.body(),type));
 }
}
