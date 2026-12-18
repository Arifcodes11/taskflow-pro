package com.taskflow.security;
import jakarta.servlet.*; import jakarta.servlet.http.*;
import org.springframework.core.Ordered; import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import java.io.IOException;
/**
 * Strict headers for JSON API responses. Scoped to /api + /actuator so Swagger UI
 * (which needs its own scripts/styles) keeps working under the global header set.
 */
@Component @Order(Ordered.HIGHEST_PRECEDENCE)
public class ApiSecurityHeadersFilter extends OncePerRequestFilter{
 @Override protected void doFilterInternal(HttpServletRequest req,HttpServletResponse res,FilterChain chain)
     throws ServletException,IOException{
   String path=req.getRequestURI();
   if(path.startsWith("/api/")||path.startsWith("/actuator/")){
     res.setHeader("Content-Security-Policy","default-src 'none'; frame-ancestors 'none'; base-uri 'none'; form-action 'none'");
     res.setHeader("Cache-Control","no-store");
     res.setHeader("X-Content-Type-Options","nosniff");
     res.setHeader("X-Frame-Options","DENY");
     res.setHeader("Referrer-Policy","no-referrer");
     res.setHeader("X-Permitted-Cross-Domain-Policies","none");
   }
   chain.doFilter(req,res);
 }
}
