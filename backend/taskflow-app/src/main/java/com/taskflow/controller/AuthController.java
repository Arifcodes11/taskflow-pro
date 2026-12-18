package com.taskflow.controller;
import com.taskflow.dto.Dtos.*; import com.taskflow.model.User;
import com.taskflow.security.RateLimiter;
import com.taskflow.service.*;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;
import java.util.Locale; import java.util.Map;
@RestController @RequestMapping("/api")
public class AuthController{
 private final AuthService auth; private final TenantService tenant; private final RateLimiter limiter;
 public AuthController(AuthService a,TenantService t,RateLimiter l){auth=a;tenant=t;limiter=l;}
 @GetMapping("/health") public Map<String,String> health(){
   return Map.of("status","UP","app","TaskFlow Pro","version","1.0.0","java",String.valueOf(Runtime.version().feature())); }
 @PostMapping("/auth/register") public AuthResponse register(@Valid @RequestBody RegisterRequest r,HttpServletRequest req){
   String ip=RateLimiter.clientIp(req);
   limiter.check("register:ip:"+ip,20,3_600_000);
   limiter.check("register:"+ip+":"+norm(r.email()),5,3_600_000);
   return auth.register(r); }
 @PostMapping("/auth/login") public AuthResponse login(@Valid @RequestBody LoginRequest r,HttpServletRequest req){
   String ip=RateLimiter.clientIp(req);
   String key="login:"+ip+":"+norm(r.email());
   limiter.check("login:ip:"+ip,60,900_000);
   limiter.check(key,10,900_000);
   AuthResponse res=auth.login(r);
   limiter.clear(key); // a successful login resets the per-account counter
   return res; }
 @PostMapping("/auth/refresh") public AuthResponse refresh(@Valid @RequestBody RefreshRequest r,HttpServletRequest req){
   limiter.check("refresh:ip:"+RateLimiter.clientIp(req),60,900_000);
   return auth.refresh(r.refreshToken()); }
 @PostMapping("/auth/logout") public Map<String,Boolean> logout(@Valid @RequestBody RefreshRequest r){
   auth.logout(r.refreshToken()); return Map.of("ok",true); }
 @GetMapping("/auth/me") public UserDto me(){ User u=tenant.currentUser(); return new UserDto(u.getId(),u.getName(),u.getEmail()); }
 private static String norm(String email){ return email==null?"":email.trim().toLowerCase(Locale.ROOT); }
}
