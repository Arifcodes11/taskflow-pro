package com.taskflow.websocket;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.*;
import org.springframework.web.socket.handler.TextWebSocketHandler;
import java.time.Instant; import java.util.*; import java.util.concurrent.*;
/** Native WebSocket hub: sessions are bound to one workspace at handshake; events never cross tenants. */
@Component
public class LiveUpdates extends TextWebSocketHandler{
 private final Map<Long,Set<WebSocketSession>> byWorkspace=new ConcurrentHashMap<>();
 @Override public void afterConnectionEstablished(WebSocketSession session){
   Long wid=(Long)session.getAttributes().get("workspaceId");
   if(wid!=null) byWorkspace.computeIfAbsent(wid,k->ConcurrentHashMap.newKeySet()).add(session);
 }
 @Override public void afterConnectionClosed(WebSocketSession session,CloseStatus status){
   Long wid=(Long)session.getAttributes().get("workspaceId");
   if(wid!=null){ Set<WebSocketSession> s=byWorkspace.get(wid); if(s!=null) s.remove(session); }
 }
 public void broadcast(Long workspaceId,String type,Long issueId,String message){
   Set<WebSocketSession> sessions=byWorkspace.getOrDefault(workspaceId,Set.of());
   String json="{\"type\":\""+esc(type)+"\",\"workspaceId\":"+workspaceId
     +",\"issueId\":"+(issueId==null?"null":issueId)
     +",\"message\":\""+esc(message)+"\",\"at\":\""+Instant.now()+"\"}";
   for(WebSocketSession s:sessions){
     if(s.isOpen()){ try{ synchronized(s){ s.sendMessage(new TextMessage(json)); } }catch(Exception ignored){} }
   }
 }
 private String esc(String s){ return s==null?"":s.replace("\\","\\\\").replace("\"","\\\""); }
}
