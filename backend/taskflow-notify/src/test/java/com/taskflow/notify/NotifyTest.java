package com.taskflow.notify;
import org.junit.jupiter.api.Test; import static org.junit.jupiter.api.Assertions.*;
class NotifyTest{
 @Test void templatesAndPayload(){
   var m=EmailTemplates.invite("a@b.com","Acme","MEMBER","tok123");
   assertTrue(m.subject().contains("Acme")); assertTrue(m.body().contains("tok123"));
   String json=new QueuePayload("INVITE",m).toJson();
   assertTrue(json.contains("\"type\":\"INVITE\"")); assertTrue(json.contains("a@b.com"));
 }
 @Test void backoff(){ var p=RetryPolicy.defaults();
   assertEquals(30_000,p.delayMillis(0)); assertEquals(60_000,p.delayMillis(1));
   assertTrue(p.delayMillis(20)<=30*60_000); assertTrue(p.shouldRetry(4)); assertFalse(p.shouldRetry(5)); }
}
