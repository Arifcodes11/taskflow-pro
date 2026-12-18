package com.taskflow.controller;
import com.taskflow.dto.Dtos.*; import com.taskflow.repository.NotificationRepository;
import com.taskflow.service.*;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import java.util.List; import java.util.Map;
@RestController @RequestMapping("/api/notifications") @Transactional
public class NotificationController{
 private final NotificationRepository notifications; private final TenantService tenant; private final Mapper mapper;
 public NotificationController(NotificationRepository n,TenantService t,Mapper m){notifications=n;tenant=t;mapper=m;}
 @GetMapping public List<NotificationDto> list(){
   return notifications.findByUserIdOrderByCreatedAtDesc(tenant.currentUserId(),org.springframework.data.domain.PageRequest.of(0,100)).stream().map(mapper::notification).toList(); }
 @PatchMapping("/{id}/read") public Map<String,Boolean> read(@PathVariable Long id){
   var n=notifications.findByIdAndUserId(id,tenant.currentUserId())
     .orElseThrow(()->ApiException.notFound("Notification not found"));
   n.setRead(true); notifications.save(n); return Map.of("ok",true); }
}
