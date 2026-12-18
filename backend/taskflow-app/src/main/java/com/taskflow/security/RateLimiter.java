package com.taskflow.security;
import com.taskflow.service.ApiException;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
/**
 * Sliding-window rate limiter for auth/abuse-sensitive endpoints.
 * In-memory and per-instance: correct for the single free-tier instance this runs on;
 * a multi-instance deployment would need a shared store (e.g. Redis) instead.
 */
@Component
public class RateLimiter{
 private final Map<String,Deque<Long>> hits=new ConcurrentHashMap<>();
 private static final int MAX_KEYS=50_000;

 /** Records one attempt; throws 429 when the key exceeds limit within the window. */
 public void check(String key,int limit,long windowMs){
   long now=System.currentTimeMillis();
   if(hits.size()>MAX_KEYS) prune(now,windowMs);
   Deque<Long> q=hits.computeIfAbsent(key,k->new ArrayDeque<>());
   synchronized(q){
     while(!q.isEmpty() && q.peekFirst()<=now-windowMs) q.pollFirst();
     if(q.size()>=limit)
       throw new ApiException(HttpStatus.TOO_MANY_REQUESTS,"Too many attempts. Please wait a few minutes and try again.");
     q.addLast(now);
   }
 }
 public void clear(String key){ hits.remove(key); }
 private void prune(long now,long windowMs){
   hits.entrySet().removeIf(e->{ synchronized(e.getValue()){
     while(!e.getValue().isEmpty() && e.getValue().peekFirst()<=now-windowMs) e.getValue().pollFirst();
     return e.getValue().isEmpty(); }});
 }
 /** Client IP. server.forward-headers-strategy=framework makes getRemoteAddr proxy-aware on Render. */
 public static String clientIp(HttpServletRequest req){
   String ip=req.getRemoteAddr();
   return ip==null?"unknown":ip;
 }
}
