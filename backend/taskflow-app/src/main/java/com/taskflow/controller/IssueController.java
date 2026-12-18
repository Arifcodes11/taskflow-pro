package com.taskflow.controller;
import com.taskflow.dto.Dtos.*; import com.taskflow.model.*; import com.taskflow.notify.EmailTemplates;
import com.taskflow.repository.*; import com.taskflow.rules.*; import com.taskflow.service.*;
import com.taskflow.websocket.LiveUpdates;
import jakarta.persistence.criteria.*;
import jakarta.validation.Valid;
import org.springframework.cache.annotation.*;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.*;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import java.io.IOException; import java.util.*;
@RestController @RequestMapping("/api/workspaces/{wid}/issues") @Transactional
public class IssueController{
 private final IssueRepository issues; private final ProjectRepository projects;
 private final LabelRepository labels; private final MembershipRepository memberships;
 private final CommentRepository comments; private final AttachmentRepository attachments;
 private final AuditLogRepository audit; private final TenantService tenant;
 private final Mapper mapper; private final NotifyService notify;
 private final AuditService auditService; private final LiveUpdates live;
 public IssueController(IssueRepository i,ProjectRepository p,LabelRepository l,MembershipRepository m,
   CommentRepository c,AttachmentRepository at,AuditLogRepository au,TenantService t,Mapper mp,
   NotifyService n,AuditService as,LiveUpdates lv){
   issues=i;projects=p;labels=l;memberships=m;comments=c;attachments=at;audit=au;tenant=t;mapper=mp;notify=n;auditService=as;live=lv; }

 /** Search + filter + pagination, always scoped to the caller's tenant. */
 @GetMapping public PageDto<IssueDto> search(@PathVariable Long wid,
     @RequestParam(required=false) String q,@RequestParam(required=false) String status,
     @RequestParam(required=false) String priority,@RequestParam(required=false) Long assigneeId,
     @RequestParam(required=false) Long projectId,@RequestParam(required=false) Long labelId,
     @RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="20") int size,
     @RequestParam(defaultValue="createdAt,desc") String sort){
   tenant.requireMembership(wid);
   Specification<Issue> spec=(root,query,cb)->{
     List<Predicate> ps=new ArrayList<>();
     ps.add(cb.equal(root.get("workspace").get("id"),wid));
     if(q!=null && !q.isBlank()){
       String like="%"+q.trim().toLowerCase(Locale.ROOT)+"%";
       ps.add(cb.or(cb.like(cb.lower(root.get("title")),like),
                    cb.like(cb.lower(cb.coalesce(root.get("description"),"")),like)));
     }
     if(status!=null) ps.add(cb.equal(root.get("status"),IssueStatus.parse(status)));
     if(priority!=null) ps.add(cb.equal(root.get("priority"),Priority.parse(priority)));
     if(assigneeId!=null) ps.add(cb.equal(root.get("assignee").get("id"),assigneeId));
     if(projectId!=null) ps.add(cb.equal(root.get("project").get("id"),projectId));
     if(labelId!=null) ps.add(cb.equal(root.join("labels").get("id"),labelId));
     query.distinct(true);
     return cb.and(ps.toArray(new Predicate[0]));
   };
   String[] s=sort.split(","); String field=Set.of("createdAt","updatedAt","dueDate","priority","title").contains(s[0])?s[0]:"createdAt";
   Sort sorting=Sort.by(s.length>1 && s[1].equalsIgnoreCase("asc")?Sort.Direction.ASC:Sort.Direction.DESC,field);
   var p=issues.findAll(spec,PageRequest.of(Math.max(page,0),Math.min(Math.max(size,1),100),sorting));
   return new PageDto<>(p.getContent().stream().map(mapper::issue).toList(),
     p.getTotalElements(),p.getTotalPages(),p.getNumber(),p.getSize());
 }

 @PostMapping
 @Caching(evict={@CacheEvict(value="taskflow:dashboard",key="#wid"),@CacheEvict(value="taskflow:projects",key="#wid")})
 public IssueDto create(@PathVariable Long wid,@Valid @RequestBody IssueCreateRequest r){
   Membership mine=tenant.requireMembership(wid);
   if(!Permissions.canCreateIssue(mine.getRole())) throw ApiException.forbidden("You cannot create issues");
   Project project=projects.findByIdAndWorkspaceId(r.projectId(),wid)
     .orElseThrow(()->ApiException.notFound("Project not found in this workspace"));
   User me=tenant.currentUser();
   Issue issue=new Issue(mine.getWorkspace(),project,r.title().trim(),me);
   issue.setDescription(r.description());
   issue.setStatus(IssueStatus.parse(r.status())); issue.setPriority(Priority.parse(r.priority()));
   issue.setDueDate(r.dueDate());
   if(r.assigneeId()!=null) issue.setAssignee(requireMemberUser(wid,r.assigneeId()));
   issue.setLabels(resolveLabels(wid,r.labelIds()));
   issues.save(issue);
   auditService.log(mine.getWorkspace(),issue,me,"ISSUE_CREATED","Created \""+issue.getTitle()+"\"");
   if(issue.getAssignee()!=null && !issue.getAssignee().getId().equals(me.getId())){
     notify.notify(issue.getAssignee(),"Assigned to you",issue.getTitle());
     notify.queueEmail(EmailTemplates.assigned(issue.getAssignee().getEmail(),issue.getTitle(),mine.getWorkspace().getName()),"ASSIGNED");
   }
   live.broadcast(wid,"ISSUE_CREATED",issue.getId(),me.getName()+" created \""+issue.getTitle()+"\"");
   return mapper.issue(issue);
 }

 @GetMapping("/{id}") public IssueDetailDto detail(@PathVariable Long wid,@PathVariable Long id){
   tenant.requireMembership(wid);
   Issue issue=requireIssue(wid,id);
   IssueDto d=mapper.issue(issue);
   return new IssueDetailDto(d.id(),d.projectId(),d.projectKey(),d.projectName(),d.title(),d.description(),d.status(),d.priority(),
     d.assigneeId(),d.assigneeName(),d.reporterId(),d.reporterName(),d.dueDate(),d.labelIds(),d.labels(),d.commentCount(),
     d.version(),d.createdAt(),d.updatedAt(),
     comments.findByIssueIdOrderByCreatedAtAsc(id).stream().map(mapper::comment).toList(),
     attachments.findByIssueIdOrderByCreatedAtAsc(id).stream().map(mapper::attachment).toList(),
     audit.findByIssueIdOrderByCreatedAtDesc(id).stream().map(mapper::audit).toList());
 }

 @PatchMapping("/{id}")
 @Caching(evict={@CacheEvict(value="taskflow:dashboard",key="#wid"),@CacheEvict(value="taskflow:projects",key="#wid")})
 public IssueDto patch(@PathVariable Long wid,@PathVariable Long id,@Valid @RequestBody IssuePatchRequest r){
   Membership mine=tenant.requireMembership(wid);
   Issue issue=requireIssue(wid,id);
   if(r.version()==null) throw ApiException.bad("version is required for optimistic locking");
   if(!r.version().equals(issue.getVersion()))
     throw ApiException.conflict("This issue was changed by someone else (version "+issue.getVersion()+"). Reload and try again.");
   User me=tenant.currentUser();
   List<String> changes=new ArrayList<>();
   if(r.title()!=null && !r.title().isBlank()){ issue.setTitle(r.title().trim()); changes.add("title"); }
   if(r.description()!=null){ issue.setDescription(r.description()); changes.add("description"); }
   if(r.status()!=null){
     IssueStatus next=IssueStatus.parse(r.status());
     if(!IssueWorkflow.canTransition(issue.getStatus(),next))
       throw ApiException.bad("Cannot move issue from "+issue.getStatus()+" to "+next);
     if(next!=issue.getStatus()){ changes.add("status "+issue.getStatus()+" -> "+next); issue.setStatus(next); }
   }
   if(r.priority()!=null){ issue.setPriority(Priority.parse(r.priority())); changes.add("priority "+r.priority()); }
   User previousAssignee=issue.getAssignee();
   if(r.assigneeId()!=null){
     if(r.assigneeId()<=0){ issue.setAssignee(null); changes.add("unassigned"); }
     else{ issue.setAssignee(requireMemberUser(wid,r.assigneeId())); changes.add("assignee "+issue.getAssignee().getName()); }
   }
   if(r.dueDate()!=null){ issue.setDueDate(r.dueDate()); changes.add("due date"); }
   if(r.labelIds()!=null){ issue.setLabels(resolveLabels(wid,r.labelIds())); changes.add("labels"); }
   issues.saveAndFlush(issue); // @Version increments here; a concurrent write fails with 409
   auditService.log(mine.getWorkspace(),issue,me,"ISSUE_UPDATED",
     "Updated \""+issue.getTitle()+"\" ("+String.join(", ",changes)+")");
   if(issue.getAssignee()!=null && (previousAssignee==null || !previousAssignee.getId().equals(issue.getAssignee().getId()))
       && !issue.getAssignee().getId().equals(me.getId())){
     notify.notify(issue.getAssignee(),"Assigned to you",issue.getTitle());
     notify.queueEmail(EmailTemplates.assigned(issue.getAssignee().getEmail(),issue.getTitle(),mine.getWorkspace().getName()),"ASSIGNED");
   }
   live.broadcast(wid,"ISSUE_UPDATED",issue.getId(),me.getName()+" updated \""+issue.getTitle()+"\"");
   return mapper.issue(issue);
 }

 @DeleteMapping("/{id}")
 @Caching(evict={@CacheEvict(value="taskflow:dashboard",key="#wid"),@CacheEvict(value="taskflow:projects",key="#wid")})
 public Map<String,Boolean> delete(@PathVariable Long wid,@PathVariable Long id){
   Membership mine=tenant.requireMembership(wid);
   Issue issue=requireIssue(wid,id);
   boolean isReporter=issue.getReporter().getId().equals(tenant.currentUserId());
   if(!Permissions.canDeleteIssue(mine.getRole(),isReporter))
     throw ApiException.forbidden("Only admins, managers or the reporter can delete this issue");
   String title=issue.getTitle();
   comments.deleteByIssueId(id); attachments.deleteByIssueId(id); audit.deleteByIssueId(id);
   issues.delete(issue);
   auditService.log(mine.getWorkspace(),null,tenant.currentUser(),"ISSUE_DELETED","Deleted \""+title+"\"");
   live.broadcast(wid,"ISSUE_DELETED",id,"Issue \""+title+"\" was deleted");
   return Map.of("ok",true);
 }

 @PostMapping("/{id}/comments")
 @CacheEvict(value="taskflow:dashboard",key="#wid")
 public CommentDto comment(@PathVariable Long wid,@PathVariable Long id,@Valid @RequestBody CommentRequest r){
   Membership mine=tenant.requireMembership(wid);
   Issue issue=requireIssue(wid,id);
   User me=tenant.currentUser();
   Comment c=comments.save(new Comment(issue,me,r.body().trim()));
   auditService.log(mine.getWorkspace(),issue,me,"COMMENT_ADDED","Commented on \""+issue.getTitle()+"\"");
   Set<Long> notified=new HashSet<>();
   for(User u:new User[]{issue.getAssignee(),issue.getReporter()}){
     if(u!=null && !u.getId().equals(me.getId()) && notified.add(u.getId())){
       notify.notify(u,"New comment on "+issue.getTitle(),me.getName()+": "+r.body().trim());
       notify.queueEmail(EmailTemplates.comment(u.getEmail(),issue.getTitle(),me.getName()),"COMMENT");
     }
   }
   live.broadcast(wid,"COMMENT_ADDED",id,me.getName()+" commented on \""+issue.getTitle()+"\"");
   return mapper.comment(c);
 }

 @PostMapping(value="/{id}/attachments",consumes=MediaType.MULTIPART_FORM_DATA_VALUE)
 public AttachmentDto upload(@PathVariable Long wid,@PathVariable Long id,@RequestParam("file") MultipartFile file) throws IOException{
   Membership mine=tenant.requireMembership(wid);
   Issue issue=requireIssue(wid,id);
   if(file.isEmpty()) throw ApiException.bad("File is empty");
   if(file.getSize()>5L*1024*1024) throw new ApiException(HttpStatus.PAYLOAD_TOO_LARGE,"Attachment exceeds the 5MB limit");
   String safeName=sanitizeFileName(file.getOriginalFilename());
   if(isDangerous(safeName,file.getContentType()))
     throw ApiException.bad("This file type is not allowed as an attachment");
   Attachment a=attachments.save(new Attachment(issue,safeName,
     safeContentType(file.getContentType()),file.getBytes(),tenant.currentUser()));
   auditService.log(mine.getWorkspace(),issue,tenant.currentUser(),"ATTACHMENT_ADDED","Attached "+a.getFileName());
   live.broadcast(wid,"ATTACHMENT_ADDED",id,"Attachment "+a.getFileName()+" added");
   return mapper.attachment(a);
 }

 @GetMapping("/{id}/attachments/{aid}")
 public ResponseEntity<byte[]> download(@PathVariable Long wid,@PathVariable Long id,@PathVariable Long aid){
   tenant.requireMembership(wid);
   requireIssue(wid,id);
   Attachment a=attachments.findByIdAndIssueId(aid,id).orElseThrow(()->ApiException.notFound("Attachment not found"));
   // Always a download (never inline), nosniff, and only allowlisted content types
   // are echoed back — uploaded HTML/SVG can never execute in the app origin.
   return ResponseEntity.ok()
     .header(HttpHeaders.CONTENT_DISPOSITION,"attachment; filename=\""+sanitizeFileName(a.getFileName())+"\"")
     .header("X-Content-Type-Options","nosniff")
     .header(HttpHeaders.CACHE_CONTROL,"private, no-store")
     .contentType(MediaType.parseMediaType(safeContentType(a.getContentType())))
     .body(a.getData());
 }

 @GetMapping("/{id}/audit") public List<AuditDto> audit(@PathVariable Long wid,@PathVariable Long id){
   tenant.requireMembership(wid); requireIssue(wid,id);
   return audit.findByIssueIdOrderByCreatedAtDesc(id).stream().map(mapper::audit).toList();
 }


 // --- Attachment safety helpers ---
 private static final Set<String> BLOCKED_EXT=Set.of("html","htm","xhtml","shtml","svg","js","mjs","jsp","jspx",
   "php","asp","aspx","exe","dll","bat","cmd","sh","ps1","jar","war","com","scr","msi","hta","xml","xsl","swf");
 private static final Set<String> SAFE_TYPES=Set.of("text/plain","text/csv","text/markdown","application/pdf",
   "application/json","image/png","image/jpeg","image/gif","image/webp","application/zip",
   "application/msword","application/vnd.openxmlformats-officedocument.wordprocessingml.document",
   "application/vnd.ms-excel","application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
   "application/vnd.ms-powerpoint","application/vnd.openxmlformats-officedocument.presentationml.presentation");
 static String sanitizeFileName(String name){
   if(name==null||name.isBlank()) return "attachment";
   String base=name.replace('\\','/'); base=base.substring(base.lastIndexOf('/')+1);
   base=base.replaceAll("[\\r\\n\"<>|?*\u0000-\u001f]","_").trim();
   if(base.isBlank()||base.equals(".")||base.equals("..")) return "attachment";
   return base.length()>180?base.substring(0,180):base;
 }
 static boolean isDangerous(String fileName,String contentType){
   String ext=fileName.contains(".")?fileName.substring(fileName.lastIndexOf('.')+1).toLowerCase(Locale.ROOT):"";
   if(BLOCKED_EXT.contains(ext)) return true;
   if(contentType==null) return false;
   String ct=contentType.split(";")[0].trim().toLowerCase(Locale.ROOT);
   return ct.equals("text/html")||ct.equals("image/svg+xml")||ct.equals("application/xhtml+xml")
     ||ct.contains("javascript")||ct.equals("application/x-msdownload");
 }
 static String safeContentType(String contentType){
   if(contentType==null) return MediaType.APPLICATION_OCTET_STREAM_VALUE;
   String ct=contentType.split(";")[0].trim().toLowerCase(Locale.ROOT);
   return SAFE_TYPES.contains(ct)?ct:MediaType.APPLICATION_OCTET_STREAM_VALUE;
 }
 private Issue requireIssue(Long wid,Long id){
   return issues.findByIdAndWorkspaceId(id,wid).orElseThrow(()->ApiException.notFound("Issue not found in this workspace"));
 }
 private User requireMemberUser(Long wid,Long userId){
   return memberships.findByWorkspaceIdAndUserId(wid,userId)
     .orElseThrow(()->ApiException.bad("Assignee is not a member of this workspace")).getUser();
 }
 private Set<Label> resolveLabels(Long wid,List<Long> labelIds){
   if(labelIds==null||labelIds.isEmpty()) return new HashSet<>();
   List<Label> found=labels.findByIdInAndWorkspaceId(labelIds,wid);
   if(found.size()!=new HashSet<>(labelIds).size()) throw ApiException.bad("One or more labels do not belong to this workspace");
   return new HashSet<>(found);
 }
}
