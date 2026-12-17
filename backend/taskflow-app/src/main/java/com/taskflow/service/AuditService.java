package com.taskflow.service;
import com.taskflow.model.*; import com.taskflow.repository.AuditLogRepository;
import org.springframework.stereotype.Service;
@Service
public class AuditService{
 private final AuditLogRepository audit;
 public AuditService(AuditLogRepository a){audit=a;}
 public void log(Workspace w,Issue issue,User actor,String action,String detail){
   audit.save(new AuditLog(w,issue,actor,action,detail));
 }
}
