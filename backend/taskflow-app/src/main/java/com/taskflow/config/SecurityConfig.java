package com.taskflow.config;
import com.taskflow.security.JwtFilter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.*; import org.springframework.http.*;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.*;
import java.util.*;
@Configuration
public class SecurityConfig{
 @Value("${taskflow.cors-origins:*}") private String corsOrigins;
 @Bean PasswordEncoder passwordEncoder(){ return new BCryptPasswordEncoder(); }
 @Bean CorsConfigurationSource corsConfigurationSource(){
   CorsConfiguration c=new CorsConfiguration();
   List<String> origins=Arrays.stream(corsOrigins.split(",")).map(String::trim).filter(s->!s.isEmpty()).toList();
   if(origins.contains("*")) c.setAllowedOriginPatterns(List.of("*")); else c.setAllowedOriginPatterns(origins);
   c.setAllowedMethods(List.of("GET","POST","PATCH","PUT","DELETE","OPTIONS"));
   c.setAllowedHeaders(List.of("Authorization","Content-Type")); c.setAllowCredentials(false); c.setMaxAge(3600L);
   c.setExposedHeaders(List.of("Content-Disposition"));
   UrlBasedCorsConfigurationSource s=new UrlBasedCorsConfigurationSource(); s.registerCorsConfiguration("/**",c); return s;
 }
 @Bean SecurityFilterChain filterChain(HttpSecurity http,JwtFilter jwtFilter) throws Exception{
   http.csrf(csrf->csrf.disable()).cors(cors->{})
     .httpBasic(h->h.disable()).formLogin(f->f.disable()).logout(l->l.disable())
     .headers(h->h
       .frameOptions(f->f.deny())
       .contentTypeOptions(c->{})
       .referrerPolicy(r->r.policy(org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter.ReferrerPolicy.STRICT_ORIGIN_WHEN_CROSS_ORIGIN))
       .httpStrictTransportSecurity(hsts->hsts.includeSubDomains(true).maxAgeInSeconds(31536000))
       .permissionsPolicy(p->p.policy("camera=(), microphone=(), geolocation=(), payment=()")))
     .sessionManagement(s->s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
     .authorizeHttpRequests(a->a
       .requestMatchers(HttpMethod.OPTIONS,"/**").permitAll()
       .requestMatchers("/api/health","/api/auth/**","/ws","/ws/**","/actuator/health","/swagger-ui.html","/swagger-ui/**","/v3/api-docs/**").permitAll()
       .anyRequest().authenticated())
     .exceptionHandling(e->e.authenticationEntryPoint((req,res,ex)->{
        res.setStatus(401); res.setContentType(MediaType.APPLICATION_JSON_VALUE);
        res.getWriter().write("{\"error\":\"Unauthorized\",\"message\":\"Authentication required\",\"status\":401}"); }))
     .addFilterBefore(jwtFilter,UsernamePasswordAuthenticationFilter.class);
   return http.build();
 }
}
