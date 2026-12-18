package com.taskflow.controller;
import com.taskflow.dto.Dtos.*; import com.taskflow.model.*; import com.taskflow.notify.EmailTemplates;
import com.taskflow.repository.*; import com.taskflow.rules.*; import com.taskflow.service.*;
import com.taskflow.security.RateLimiter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.cache.annotation.*;
import org.springframework.data.domain.*;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import java.time.Instant; import java.time.temporal.ChronoUnit; import java.util.*;
@RestController @RequestMapping("/api") @Transactional
public class WorkspaceController{
 private final WorkspaceRepository workspaces; private final MembershipRepository memberships;
 private final InvitationRepository invitations; private final UserRepository users;
 private final LabelRepository labels; private final AuditLogRepository audit;
 private final TenantService tenant; private final Mapper mapper;
 private final NotifyService notify; private final AuditService auditService;
 private final WorkspaceQueryService query; private final RateLimiter limiter;
 public WorkspaceController(WorkspaceRepository w,MembershipRepository m,InvitationRepository i,UserRepository u,
   LabelRepository l,AuditLogRepository a,TenantService t,Mapper mp,NotifyService n,AuditService as,WorkspaceQueryService q,RateLimiter rl){
   workspaces=w;memberships=m;invitations=i;users=u;labels=l;audit=a;tenant=t;mapper=mp;notify=n;auditService=as;query=q;limiter=rl; }

 @GetMapping("/workspaces") public List<WorkspaceDto> mine(){
   return memberships.findByUserIdOrderByJoinedAtAsc(tenant.currentUserId()).stream().map(mapper::workspace).toList(); }

 @PostMapping("/workspaces") public WorkspaceDto create(@Valid @RequestBody WorkspaceRequest r){
   limiter.check("workspace-create:"+tenant.currentUserId(),30,3_600_000);
   User me=tenant.currentUser();
   String slug=TenantSlug.slugify(r.name()); String base=slug; int n=2;
   while(workspaces.existsBySlug(slug)) slug=base+"-"+(n++);
   Workspace w=workspaces.save(new Workspace(r.name().trim(),slug));
   Membership m=memberships.save(new Membership(w,me,Role.ADMIN));
   for(String[] l:new String[][]{{"bug","#ef4444"},{"feature","#22c55e"},{"design","#ec4899"},{"backend","#0284c7"},{"urgent","#f97316"}})
     labels.save(new Label(w,l[0],l[1]));
   auditService.log(w,null,me,"WORKSPACE_CREATED","Created workspace "+w.getName());
   return mapper.workspace(m);
 }

 @GetMapping("/workspaces/{id}") public WorkspaceDto get(@PathVariable Long id){
   return mapper.workspace(tenant.requireMembership(id)); }

 @PatchMapping("/workspaces/{id}") public WorkspaceDto rename(@PathVariable Long id,@Valid @RequestBody WorkspaceRequest r){
   Membership m=tenant.requireMembership(id);
   if(!Permissions.canManageWorkspace(m.getRole())) throw ApiException.forbidden("Only admins can change workspace settings");
   m.getWorkspace().setName(r.name().trim()); workspaces.save(m.getWorkspace());
   return mapper.workspace(m);
 }

 @GetMapping("/workspaces/{id}/members") public List<MemberDto> members(@PathVariable Long id){
   tenant.requireMembership(id);
   return memberships.findByWorkspaceIdOrderByJoinedAtAsc(id).stream().map(mapper::member).toList(); }

 @PostMapping("/workspaces/{id}/invites") public InviteDto invite(@PathVariable Long id,@Valid @RequestBody InviteRequest r){
   Membership mine=tenant.requireMembership(id);
   if(!Permissions.canInvite(mine.getRole())) throw ApiException.forbidden("Only admins and managers can invite members");
   limiter.check("invite:"+tenant.currentUserId(),50,3_600_000);
   Workspace w=mine.getWorkspace();
   Role role=Role.parse(r.role()==null?"MEMBER":r.role());
   // Privilege-escalation guard: only an admin may grant the ADMIN role.
   if(role==Role.ADMIN && mine.getRole()!=Role.ADMIN)
     throw ApiException.forbidden("Only admins can invite another admin");
   String email=r.email().trim().toLowerCase(Locale.ROOT);
   String token=UUID.randomUUID().toString().replace("-","")+UUID.randomUUID().toString().replace("-","");
   Invitation inv=new Invitation(w,email,role,token,Instant.now().plus(7,ChronoUnit.DAYS));
   Optional<User> existing=users.findByEmailIgnoreCase(email);
   if(existing.isPresent()){
     if(memberships.existsByWorkspaceIdAndUserId(id,existing.get().getId()))
       throw ApiException.conflict("That user is already a member of this workspace");
     memberships.save(new Membership(w,existing.get(),role));
     inv.setStatus("ACCEPTED");
     notify.notify(existing.get(),"Added to "+w.getName(),"You joined "+w.getName()+" as "+role);
   }
   invitations.save(inv);
   notify.queueEmail(EmailTemplates.invite(email,w.getName(),role.name(),token),"INVITE");
   auditService.log(w,null,tenant.currentUser(),"MEMBER_INVITED","Invited "+email+" as "+role);
   return new InviteDto(inv.getId(),email,role.name(),token,inv.getStatus(),inv.getExpiresAt());
 }

 @PostMapping("/invites/accept") public WorkspaceDto accept(@Valid @RequestBody AcceptInviteRequest r,HttpServletRequest req){
   limiter.check("invite-accept:"+RateLimiter.clientIp(req)+":"+tenant.currentUserId(),20,900_000);
   Invitation inv=invitations.findByToken(r.token()).orElseThrow(()->ApiException.notFound("Invite not found"));
   User me=tenant.currentUser();
   if(!"PENDING".equals(inv.getStatus())) throw ApiException.conflict("This invite was already used");
   if(inv.getExpiresAt().isBefore(Instant.now())) throw ApiException.conflict("This invite has expired");
   if(!inv.getEmail().equalsIgnoreCase(me.getEmail()))
     throw ApiException.forbidden("This invite was sent to a different email address");
   Workspace w=inv.getWorkspace();
   Membership m=memberships.findByWorkspaceIdAndUserId(w.getId(),me.getId())
     .orElseGet(()->memberships.save(new Membership(w,me,inv.getRole())));
   inv.setStatus("ACCEPTED"); invitations.save(inv);
   auditService.log(w,null,me,"INVITE_ACCEPTED",me.getName()+" joined as "+inv.getRole());
   return mapper.workspace(m);
 }

 @PatchMapping("/workspaces/{id}/members/{userId}") public MemberDto changeRole(
     @PathVariable Long id,@PathVariable Long userId,@Valid @RequestBody RoleRequest r){
   Membership mine=tenant.requireMembership(id);
   if(!Permissions.canManageMembers(mine.getRole())) throw ApiException.forbidden("Only admins can change roles");
   Membership target=memberships.findByWorkspaceIdAndUserId(id,userId)
     .orElseThrow(()->ApiException.notFound("Member not found"));
   Role role=Role.parse(r.role());
   if(target.getRole()==Role.ADMIN && role!=Role.ADMIN && memberships.countByWorkspaceIdAndRole(id,Role.ADMIN)<=1)
     throw ApiException.conflict("A workspace must keep at least one admin");
   target.setRole(role); memberships.save(target);
   auditService.log(mine.getWorkspace(),null,tenant.currentUser(),"ROLE_CHANGED",
     target.getUser().getName()+" is now "+role);
   return mapper.member(target);
 }

 @DeleteMapping("/workspaces/{id}/members/{userId}") public Map<String,Boolean> removeMember(
     @PathVariable Long id,@PathVariable Long userId){
   Membership mine=tenant.requireMembership(id);
   if(!Permissions.canManageMembers(mine.getRole())) throw ApiException.forbidden("Only admins can remove members");
   Membership target=memberships.findByWorkspaceIdAndUserId(id,userId)
     .orElseThrow(()->ApiException.notFound("Member not found"));
   if(target.getRole()==Role.ADMIN && memberships.countByWorkspaceIdAndRole(id,Role.ADMIN)<=1)
     throw ApiException.conflict("Cannot remove the last admin");
   memberships.delete(target);
   auditService.log(mine.getWorkspace(),null,tenant.currentUser(),"MEMBER_REMOVED",target.getUser().getName()+" was removed");
   return Map.of("ok",true);
 }

 @GetMapping("/workspaces/{id}/dashboard") public DashboardDto dashboard(@PathVariable Long id){
   tenant.requireMembership(id); return query.dashboard(id); }

 @GetMapping("/workspaces/{id}/activity") public PageDto<AuditDto> activity(
     @PathVariable Long id,@RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="20") int size){
   tenant.requireMembership(id);
   var p=audit.findByWorkspaceIdOrderByCreatedAtDesc(id,PageRequest.of(Math.max(page,0),Math.min(Math.max(size,1),100)));
   return new PageDto<>(p.getContent().stream().map(mapper::audit).toList(),p.getTotalElements(),p.getTotalPages(),p.getNumber(),p.getSize());
 }

 @GetMapping("/workspaces/{id}/labels") public List<LabelDto> labels(@PathVariable Long id){
   tenant.requireMembership(id);
   return labels.findByWorkspaceIdOrderByNameAsc(id).stream().map(mapper::label).toList(); }

 @PostMapping("/workspaces/{id}/labels") public LabelDto createLabel(@PathVariable Long id,@Valid @RequestBody LabelRequest r){
   Membership mine=tenant.requireMembership(id);
   if(!Permissions.canManageLabels(mine.getRole())) throw ApiException.forbidden("Only admins and managers can create labels");
   Label l=labels.save(new Label(mine.getWorkspace(),r.name().trim(),r.color()));
   return mapper.label(l);
 }
}
