package com.taskflow;
import com.fasterxml.jackson.databind.*;
import com.taskflow.security.JwtService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.*;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest @AutoConfigureMockMvc @ActiveProfiles("test")
class SecurityHardeningTest{
 @Autowired MockMvc mvc;
 private final ObjectMapper json=new ObjectMapper();

 private JsonNode call(MockHttpServletRequestBuilder req,int expected) throws Exception{
   String body=mvc.perform(req).andExpect(status().is(expected)).andReturn().getResponse().getContentAsString();
   return body.isBlank()?json.createObjectNode():json.readTree(body);
 }
 private JsonNode login(String email) throws Exception{
   return call(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
     .content("{\"email\":\""+email+"\",\"password\":\"Demo@123\"}"),200);
 }
 private String token(JsonNode auth){ return "Bearer "+auth.get("accessToken").asText(); }
 private long firstWorkspace(JsonNode auth) throws Exception{
   return call(get("/api/workspaces").header("Authorization",token(auth)),200).get(0).get("id").asLong();
 }
 private JsonNode register(String email) throws Exception{
   return call(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
     .content("{\"name\":\"Sec User\",\"email\":\""+email+"\",\"password\":\"secret123\"}"),200);
 }

 @Test void apiSecurityHeadersPresent() throws Exception{
   mvc.perform(get("/api/health")).andExpect(status().isOk())
     .andExpect(header().string("X-Content-Type-Options","nosniff"))
     .andExpect(header().string("X-Frame-Options","DENY"))
     .andExpect(header().string("Cache-Control","no-store"))
     .andExpect(header().exists("Content-Security-Policy"))
     .andExpect(header().exists("Referrer-Policy"));
   // Unauthenticated API access is still 401 with a generic body.
   mvc.perform(get("/api/workspaces")).andExpect(status().isUnauthorized())
     .andExpect(header().string("X-Content-Type-Options","nosniff"));
 }

 @Test void loginRateLimitedPerAccount() throws Exception{
   String email="brute-"+System.nanoTime()+"@example.com";
   for(int i=0;i<10;i++)
     mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
       .content("{\"email\":\""+email+"\",\"password\":\"wrong-password\"}"))
       .andExpect(status().isUnauthorized());
   mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
     .content("{\"email\":\""+email+"\",\"password\":\"wrong-password\"}"))
     .andExpect(status().isTooManyRequests());
 }

 @Test void passwordPolicyAndGenericDuplicateMessage() throws Exception{
   String email="policy-"+System.nanoTime()+"@example.com";
   mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
     .content("{\"name\":\"Short\",\"email\":\""+email+"\",\"password\":\"short\"}"))
     .andExpect(status().isBadRequest());
   register(email);
   String body=mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
     .content("{\"name\":\"Again\",\"email\":\""+email+"\",\"password\":\"secret123\"}"))
     .andExpect(status().isConflict()).andReturn().getResponse().getContentAsString();
   assertFalse(body.toLowerCase().contains("already exists"),"must not confirm account existence");
 }

 @Test void inviteBoundToEmailAndManagerCannotGrantAdmin() throws Exception{
   JsonNode admin=login("admin@taskflow.app"); long acme=firstWorkspace(admin);
   String invitee="bound-"+System.nanoTime()+"@example.com";
   JsonNode invite=call(post("/api/workspaces/"+acme+"/invites").header("Authorization",token(admin))
     .contentType(MediaType.APPLICATION_JSON)
     .content("{\"email\":\""+invitee+"\",\"role\":\"MEMBER\"}"),200);
   JsonNode stranger=register("stranger-"+System.nanoTime()+"@example.com");
   mvc.perform(post("/api/invites/accept").header("Authorization",token(stranger))
     .contentType(MediaType.APPLICATION_JSON)
     .content("{\"token\":\""+invite.get("token").asText()+"\"}"))
     .andExpect(status().isForbidden());
   JsonNode manager=login("manager@taskflow.app");
   mvc.perform(post("/api/workspaces/"+acme+"/invites").header("Authorization",token(manager))
     .contentType(MediaType.APPLICATION_JSON)
     .content("{\"email\":\"escalate-"+System.nanoTime()+"@example.com\",\"role\":\"ADMIN\"}"))
     .andExpect(status().isForbidden());
 }

 @Test void dangerousAttachmentsBlockedAndDownloadIsSafe() throws Exception{
   JsonNode member=login("member@taskflow.app"); long acme=firstWorkspace(member);
   long pid=call(get("/api/workspaces/"+acme+"/projects").header("Authorization",token(member)),200)
     .get(0).get("id").asLong();
   JsonNode issue=call(post("/api/workspaces/"+acme+"/issues").header("Authorization",token(member))
     .contentType(MediaType.APPLICATION_JSON)
     .content("{\"projectId\":"+pid+",\"title\":\"Attachment security probe\"}"),200);
   long id=issue.get("id").asLong();
   String url="/api/workspaces/"+acme+"/issues/"+id+"/attachments";
   mvc.perform(multipart(url).file(new MockMultipartFile("file","evil.html","text/html","<script>alert(1)</script>".getBytes()))
     .header("Authorization",token(member))).andExpect(status().isBadRequest());
   mvc.perform(multipart(url).file(new MockMultipartFile("file","evil.svg","image/svg+xml","<svg onload=alert(1)>".getBytes()))
     .header("Authorization",token(member))).andExpect(status().isBadRequest());
   // Path traversal in the filename is stripped to the base name.
   JsonNode att=call(multipart(url).file(new MockMultipartFile("file","../../notes.txt","text/plain","safe".getBytes()))
     .header("Authorization",token(member)),200);
   assertEquals("notes.txt",att.get("fileName").asText());
   mvc.perform(get(url+"/"+att.get("id").asLong()).header("Authorization",token(member)))
     .andExpect(status().isOk())
     .andExpect(header().string("Content-Disposition","attachment; filename=\"notes.txt\""))
     .andExpect(header().string("X-Content-Type-Options","nosniff"))
     .andExpect(content().contentTypeCompatibleWith(MediaType.TEXT_PLAIN));
 }

 @Test void malformedJsonAndNegativePageDoNot500() throws Exception{
   mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content("{not json"))
     .andExpect(status().isBadRequest());
   JsonNode admin=login("admin@taskflow.app"); long acme=firstWorkspace(admin);
   mvc.perform(get("/api/workspaces/"+acme+"/issues").param("page","-3").param("size","0")
     .header("Authorization",token(admin))).andExpect(status().isOk());
 }

 @Test void weakJwtSecretRejected(){
   assertThrows(IllegalStateException.class,()->new JwtService("too-short",900_000));
   assertThrows(IllegalStateException.class,()->new JwtService(null,900_000));
 }
}
