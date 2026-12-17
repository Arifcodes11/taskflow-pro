package com.taskflow.controller;
import com.taskflow.dto.Dtos.*; import com.taskflow.model.*; import com.taskflow.repository.*;
import com.taskflow.rules.Permissions; import com.taskflow.service.*;
import jakarta.validation.Valid;
import org.springframework.cache.annotation.*;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import java.util.*;
@RestController @RequestMapping("/api/workspaces/{wid}/projects") @Transactional
public class ProjectController{
 private final ProjectRepository projects; private final IssueRepository issues;
 private final CommentRepository comments; private final AttachmentRepository attachments;
 private final AuditLogRepository audit; private final TenantService tenant;
 private final Mapper mapper; private final WorkspaceQueryService query; private final AuditService auditService;
 public ProjectController(ProjectRepository p,IssueRepository i,CommentRepository c,AttachmentRepository at,
   AuditLogRepository au,TenantService t,Mapper m,WorkspaceQueryService q,AuditService as){
   projects=p;issues=i;comments=c;attachments=at;audit=au;tenant=t;mapper=m;query=q;auditService=as; }

 @GetMapping public List<ProjectDto> list(@PathVariable Long wid){
   tenant.requireMembership(wid); return query.projects(wid); }

 @PostMapping
 @Caching(evict={@CacheEvict(value="taskflow:projects",key="#wid"),@CacheEvict(value="taskflow:dashboard",key="#wid")})
 public ProjectDto create(@PathVariable Long wid,@Valid @RequestBody ProjectRequest r){
   Membership mine=tenant.requireMembership(wid);
   if(!Permissions.canManageProjects(mine.getRole())) throw ApiException.forbidden("Only admins and managers can create projects");
   String key=r.key()==null||r.key().isBlank()
     ? r.name().replaceAll("[^A-Za-z]","").toUpperCase(Locale.ROOT)
     : r.key().trim().toUpperCase(Locale.ROOT);
   if(key.length()>6) key=key.substring(0,6); if(key.isBlank()) key="PRJ";
   Project p=projects.save(new Project(mine.getWorkspace(),r.name().trim(),key,r.description(),r.color()));
   auditService.log(mine.getWorkspace(),null,tenant.currentUser(),"PROJECT_CREATED","Created project "+p.getName());
   return mapper.project(p);
 }

 @PatchMapping("/{pid}")
 @Caching(evict={@CacheEvict(value="taskflow:projects",key="#wid"),@CacheEvict(value="taskflow:dashboard",key="#wid")})
 public ProjectDto patch(@PathVariable Long wid,@PathVariable Long pid,@RequestBody ProjectPatchRequest r){
   Membership mine=tenant.requireMembership(wid);
   if(!Permissions.canManageProjects(mine.getRole())) throw ApiException.forbidden("Only admins and managers can edit projects");
   Project p=projects.findByIdAndWorkspaceId(pid,wid).orElseThrow(()->ApiException.notFound("Project not found"));
   if(r.name()!=null) p.setName(r.name().trim());
   if(r.key()!=null) p.setKey(r.key().trim().toUpperCase(Locale.ROOT));
   if(r.description()!=null) p.setDescription(r.description());
   if(r.color()!=null) p.setColor(r.color());
   return mapper.project(projects.save(p));
 }

 @DeleteMapping("/{pid}")
 @Caching(evict={@CacheEvict(value="taskflow:projects",key="#wid"),@CacheEvict(value="taskflow:dashboard",key="#wid")})
 public Map<String,Boolean> delete(@PathVariable Long wid,@PathVariable Long pid){
   Membership mine=tenant.requireMembership(wid);
   if(!Permissions.canManageProjects(mine.getRole())) throw ApiException.forbidden("Only admins and managers can delete projects");
   Project p=projects.findByIdAndWorkspaceId(pid,wid).orElseThrow(()->ApiException.notFound("Project not found"));
   for(Issue i:issues.findByProjectId(pid)){
     comments.deleteByIssueId(i.getId()); attachments.deleteByIssueId(i.getId()); audit.deleteByIssueId(i.getId());
   }
   issues.deleteAll(issues.findByProjectId(pid));
   projects.delete(p);
   auditService.log(mine.getWorkspace(),null,tenant.currentUser(),"PROJECT_DELETED","Deleted project "+p.getName());
   return Map.of("ok",true);
 }
}
