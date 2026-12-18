package com.taskflow.config;
import com.taskflow.repository.MembershipRepository; import com.taskflow.security.JwtService;
import com.taskflow.websocket.LiveUpdates;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.server.*;
import org.springframework.web.socket.WebSocketHandler;
import org.springframework.web.socket.config.annotation.*;
import org.springframework.web.socket.server.HandshakeInterceptor;
import java.util.Map;
@Configuration @EnableWebSocket
public class WebSocketConfig implements WebSocketConfigurer{
 private final LiveUpdates live; private final JwtService jwt; private final MembershipRepository memberships;
 private final String corsOrigins;
 public WebSocketConfig(LiveUpdates l,JwtService j,MembershipRepository m,
   @Value("${taskflow.cors-origins:*}") String corsOrigins){live=l;jwt=j;memberships=m;this.corsOrigins=corsOrigins;}
 @Override public void registerWebSocketHandlers(WebSocketHandlerRegistry registry){
   String[] origins=java.util.Arrays.stream(corsOrigins.split(",")).map(String::trim).filter(o->!o.isEmpty()).toArray(String[]::new);
   registry.addHandler(live,"/ws").setAllowedOriginPatterns(origins.length==0?new String[]{"*"}:origins).addInterceptors(new HandshakeInterceptor(){
     @Override public boolean beforeHandshake(ServerHttpRequest req,ServerHttpResponse res,WebSocketHandler h,Map<String,Object> attrs){
       // /ws?token=<jwt>&workspaceId=<id> — both the token and tenant membership are verified here.
       Map<String,String> q=query(req.getURI().getRawQuery());
       try{
         Long userId=jwt.parseUserId(q.getOrDefault("token",""));
         Long workspaceId=Long.valueOf(q.getOrDefault("workspaceId","-1"));
         if(!memberships.existsByWorkspaceIdAndUserId(workspaceId,userId)){ reject(res); return false; }
         attrs.put("userId",userId); attrs.put("workspaceId",workspaceId); return true;
       }catch(Exception e){ reject(res); return false; }
     }
     private void reject(ServerHttpResponse res){
       if(res instanceof ServletServerHttpResponse s) s.getServletResponse().setStatus(403);
     }
     @Override public void afterHandshake(ServerHttpRequest r,ServerHttpResponse s,WebSocketHandler h,Exception e){}
     private Map<String,String> query(String raw){
       Map<String,String> map=new java.util.HashMap<>();
       if(raw==null) return map;
       for(String pair:raw.split("&")){ String[] kv=pair.split("=",2);
         if(kv.length==2) map.put(kv[0],java.net.URLDecoder.decode(kv[1],java.nio.charset.StandardCharsets.UTF_8)); }
       return map;
     }
   });
 }
}
