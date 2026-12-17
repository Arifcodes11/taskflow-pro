package com.taskflow.controller;
import com.taskflow.dto.Dtos.*; import com.taskflow.model.User;
import com.taskflow.service.*;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;
import java.util.Map;
@RestController @RequestMapping("/api")
public class AuthController{
 private final AuthService auth; private final TenantService tenant;
 public AuthController(AuthService a,TenantService t){auth=a;tenant=t;}
 @GetMapping("/health") public Map<String,String> health(){
   return Map.of("status","UP","app","TaskFlow Pro","version","1.0.0","java",String.valueOf(Runtime.version().feature())); }
 @PostMapping("/auth/register") public AuthResponse register(@Valid @RequestBody RegisterRequest r){ return auth.register(r); }
 @PostMapping("/auth/login") public AuthResponse login(@Valid @RequestBody LoginRequest r){ return auth.login(r); }
 @PostMapping("/auth/refresh") public AuthResponse refresh(@Valid @RequestBody RefreshRequest r){ return auth.refresh(r.refreshToken()); }
 @PostMapping("/auth/logout") public Map<String,Boolean> logout(@Valid @RequestBody RefreshRequest r){
   auth.logout(r.refreshToken()); return Map.of("ok",true); }
 @GetMapping("/auth/me") public UserDto me(){ User u=tenant.currentUser(); return new UserDto(u.getId(),u.getName(),u.getEmail()); }
}
