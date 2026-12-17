package com.taskflow;
import com.fasterxml.jackson.databind.*;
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
class TaskFlowApiTest{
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
 private long firstProject(JsonNode auth,long wid) throws Exception{
   return call(get("/api/workspaces/"+wid+"/projects").header("Authorization",token(auth)),200).get(0).get("id").asLong();
 }

 @Test void healthAndDemoLogin() throws Exception{
   mvc.perform(get("/api/health")).andExpect(status().isOk())
     .andExpect(jsonPath("$.status").value("UP")).andExpect(jsonPath("$.app").value("TaskFlow Pro"));
   JsonNode admin=login("admin@taskflow.app");
   JsonNode ws=call(get("/api/workspaces").header("Authorization",token(admin)),200);
   assertEquals("Acme Product",ws.get(0).get("name").asText());
   assertEquals("ADMIN",ws.get(0).get("role").asText());
   assertTrue(ws.get(0).get("memberCount").asLong()>=3);
 }

 @Test void tenantIsolation() throws Exception{
   JsonNode admin=login("admin@taskflow.app"); long acme=firstWorkspace(admin);
   JsonNode outsider=login("outsider@taskflow.app"); long globex=firstWorkspace(outsider);
   assertNotEquals(acme,globex);
   // Outsider cannot read anything of Acme, and vice versa.
   for(String path:new String[]{"/api/workspaces/"+acme,"/api/workspaces/"+acme+"/issues",
       "/api/workspaces/"+acme+"/dashboard","/api/workspaces/"+acme+"/members",
       "/api/workspaces/"+acme+"/projects","/api/workspaces/"+acme+"/activity"}){
     mvc.perform(get(path).header("Authorization",token(outsider))).andExpect(status().isForbidden());
   }
   mvc.perform(get("/api/workspaces/"+globex+"/issues").header("Authorization",token(admin)))
     .andExpect(status().isForbidden());
   // Globex sees its confidential issue; Acme search never surfaces it.
   JsonNode globexIssues=call(get("/api/workspaces/"+globex+"/issues").header("Authorization",token(outsider)),200);
   assertEquals(1,globexIssues.get("totalElements").asLong());
   JsonNode search=call(get("/api/workspaces/"+acme+"/issues").param("q","Globex confidential")
     .header("Authorization",token(admin)),200);
   assertEquals(0,search.get("totalElements").asLong());
   // Cross-tenant issue id access is denied even with a valid id.
   long globexIssue=globexIssues.get("content").get(0).get("id").asLong();
   mvc.perform(get("/api/workspaces/"+acme+"/issues/"+globexIssue).header("Authorization",token(admin)))
     .andExpect(status().isNotFound());
   // Assignee must belong to the tenant.
   long pid=firstProject(admin,acme);
   long outsiderId=outsider.get("user").get("id").asLong();
   mvc.perform(post("/api/workspaces/"+acme+"/issues").header("Authorization",token(admin))
     .contentType(MediaType.APPLICATION_JSON)
     .content("{\"projectId\":"+pid+",\"title\":\"Cross tenant assign\",\"assigneeId\":"+outsiderId+"}"))
     .andExpect(status().isBadRequest());
 }

 @Test void refreshRotationAndReuseRevocation() throws Exception{
   String email="rotate-"+System.nanoTime()+"@example.com";
   JsonNode auth=call(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
     .content("{\"name\":\"Rotate User\",\"email\":\""+email+"\",\"password\":\"secret123\"}"),200);
   String first=auth.get("refreshToken").asText();
   JsonNode rotated=call(post("/api/auth/refresh").contentType(MediaType.APPLICATION_JSON)
     .content("{\"refreshToken\":\""+first+"\"}"),200);
   String second=rotated.get("refreshToken").asText();
   assertNotEquals(first,second);
   // Reusing the rotated-out token is theft: 401 and every session is revoked.
   mvc.perform(post("/api/auth/refresh").contentType(MediaType.APPLICATION_JSON)
     .content("{\"refreshToken\":\""+first+"\"}")).andExpect(status().isUnauthorized());
   mvc.perform(post("/api/auth/refresh").contentType(MediaType.APPLICATION_JSON)
     .content("{\"refreshToken\":\""+second+"\"}")).andExpect(status().isUnauthorized());
 }

 @Test void rbacMemberLimits() throws Exception{
   JsonNode admin=login("admin@taskflow.app"); long acme=firstWorkspace(admin);
   JsonNode member=login("member@taskflow.app");
   long pid=firstProject(member,acme);
   long memberId=member.get("user").get("id").asLong();
   mvc.perform(post("/api/workspaces/"+acme+"/projects").header("Authorization",token(member))
     .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Nope\",\"key\":\"NOPE\"}"))
     .andExpect(status().isForbidden());
   mvc.perform(delete("/api/workspaces/"+acme+"/projects/"+pid).header("Authorization",token(member)))
     .andExpect(status().isForbidden());
   mvc.perform(patch("/api/workspaces/"+acme+"/members/"+memberId).header("Authorization",token(member))
     .contentType(MediaType.APPLICATION_JSON).content("{\"role\":\"ADMIN\"}"))
     .andExpect(status().isForbidden());
   mvc.perform(post("/api/workspaces/"+acme+"/invites").header("Authorization",token(member))
     .contentType(MediaType.APPLICATION_JSON).content("{\"email\":\"x@example.com\",\"role\":\"MEMBER\"}"))
     .andExpect(status().isForbidden());
   // But members can create issues and comment.
   JsonNode issue=call(post("/api/workspaces/"+acme+"/issues").header("Authorization",token(member))
     .contentType(MediaType.APPLICATION_JSON)
     .content("{\"projectId\":"+pid+",\"title\":\"Member-created issue\",\"priority\":\"LOW\"}"),200);
   call(post("/api/workspaces/"+acme+"/issues/"+issue.get("id").asLong()+"/comments")
     .header("Authorization",token(member)).contentType(MediaType.APPLICATION_JSON)
     .content("{\"body\":\"Working on this\"}"),200);
 }

 @Test void optimisticLockingConflict() throws Exception{
   JsonNode member=login("member@taskflow.app"); long acme=firstWorkspace(member);
   long pid=firstProject(member,acme);
   JsonNode issue=call(post("/api/workspaces/"+acme+"/issues").header("Authorization",token(member))
     .contentType(MediaType.APPLICATION_JSON)
     .content("{\"projectId\":"+pid+",\"title\":\"Locking probe\"}"),200);
   long id=issue.get("id").asLong(); long version=issue.get("version").asLong();
   JsonNode updated=call(patch("/api/workspaces/"+acme+"/issues/"+id).header("Authorization",token(member))
     .contentType(MediaType.APPLICATION_JSON)
     .content("{\"status\":\"IN_PROGRESS\",\"version\":"+version+"}"),200);
   assertEquals(version+1,updated.get("version").asLong());
   mvc.perform(patch("/api/workspaces/"+acme+"/issues/"+id).header("Authorization",token(member))
     .contentType(MediaType.APPLICATION_JSON)
     .content("{\"status\":\"IN_REVIEW\",\"version\":"+version+"}"))
     .andExpect(status().isConflict());
 }

 @Test void searchFilterPagination() throws Exception{
   JsonNode admin=login("admin@taskflow.app"); long acme=firstWorkspace(admin);
   JsonNode byQuery=call(get("/api/workspaces/"+acme+"/issues").param("q","Redis")
     .header("Authorization",token(admin)),200);
   assertTrue(byQuery.get("totalElements").asLong()>=1);
   assertTrue(byQuery.get("content").get(0).get("title").asText().contains("Redis"));
   JsonNode urgent=call(get("/api/workspaces/"+acme+"/issues").param("priority","URGENT")
     .header("Authorization",token(admin)),200);
   for(JsonNode i:urgent.get("content")) assertEquals("URGENT",i.get("priority").asText());
   JsonNode page=call(get("/api/workspaces/"+acme+"/issues").param("size","2").param("page","0")
     .header("Authorization",token(admin)),200);
   assertEquals(2,page.get("content").size());
   assertTrue(page.get("totalElements").asLong()>=12);
   assertTrue(page.get("totalPages").asInt()>=6);
   JsonNode dashboard=call(get("/api/workspaces/"+acme+"/dashboard").header("Authorization",token(admin)),200);
   assertEquals(3,dashboard.get("totalProjects").asLong());
   assertTrue(dashboard.get("byStatus").has("TODO"));
 }

 @Test void inviteFlowPendingAndExisting() throws Exception{
   JsonNode admin=login("admin@taskflow.app"); long acme=firstWorkspace(admin);
   String email="invitee-"+System.nanoTime()+"@example.com";
   JsonNode invite=call(post("/api/workspaces/"+acme+"/invites").header("Authorization",token(admin))
     .contentType(MediaType.APPLICATION_JSON)
     .content("{\"email\":\""+email+"\",\"role\":\"MEMBER\"}"),200);
   assertEquals("PENDING",invite.get("status").asText());
   JsonNode invitee=call(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
     .content("{\"name\":\"Invitee\",\"email\":\""+email+"\",\"password\":\"secret123\"}"),200);
   JsonNode accepted=call(post("/api/invites/accept").header("Authorization",token(invitee))
     .contentType(MediaType.APPLICATION_JSON)
     .content("{\"token\":\""+invite.get("token").asText()+"\"}"),200);
   assertEquals("Acme Product",accepted.get("name").asText());
   // Inviting an existing user adds them immediately.
   String email2="existing-"+System.nanoTime()+"@example.com";
   call(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
     .content("{\"name\":\"Existing\",\"email\":\""+email2+"\",\"password\":\"secret123\"}"),200);
   JsonNode invite2=call(post("/api/workspaces/"+acme+"/invites").header("Authorization",token(admin))
     .contentType(MediaType.APPLICATION_JSON)
     .content("{\"email\":\""+email2+"\",\"role\":\"MANAGER\"}"),200);
   assertEquals("ACCEPTED",invite2.get("status").asText());
 }

 @Test void attachmentUploadDownloadAndAudit() throws Exception{
   JsonNode member=login("member@taskflow.app"); long acme=firstWorkspace(member);
   long pid=firstProject(member,acme);
   JsonNode issue=call(post("/api/workspaces/"+acme+"/issues").header("Authorization",token(member))
     .contentType(MediaType.APPLICATION_JSON)
     .content("{\"projectId\":"+pid+",\"title\":\"Attachment probe\"}"),200);
   long id=issue.get("id").asLong();
   MockMultipartFile file=new MockMultipartFile("file","notes.txt","text/plain","hello taskflow".getBytes());
   JsonNode att=call(multipart("/api/workspaces/"+acme+"/issues/"+id+"/attachments")
     .file(file).header("Authorization",token(member)),200);
   String downloaded=mvc.perform(get("/api/workspaces/"+acme+"/issues/"+id+"/attachments/"+att.get("id").asLong())
     .header("Authorization",token(member))).andExpect(status().isOk())
     .andReturn().getResponse().getContentAsString();
   assertEquals("hello taskflow",downloaded);
   JsonNode auditTrail=call(get("/api/workspaces/"+acme+"/issues/"+id+"/audit")
     .header("Authorization",token(member)),200);
   boolean sawAttachment=false;
   for(JsonNode a:auditTrail) if("ATTACHMENT_ADDED".equals(a.get("action").asText())) sawAttachment=true;
   assertTrue(sawAttachment);
   // Outsider cannot download it through their own tenant either.
   JsonNode outsider=login("outsider@taskflow.app"); long globex=firstWorkspace(outsider);
   mvc.perform(get("/api/workspaces/"+globex+"/issues/"+id+"/attachments/"+att.get("id").asLong())
     .header("Authorization",token(outsider))).andExpect(status().isNotFound());
 }
}
