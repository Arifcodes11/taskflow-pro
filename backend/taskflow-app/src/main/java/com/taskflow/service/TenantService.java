package com.taskflow.service;
import com.taskflow.model.*; import com.taskflow.repository.*;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
/**
 * Multi-tenancy guard. Every workspace-scoped endpoint must resolve membership through here:
 * a non-member can never reach another tenant's projects, issues, members or activity.
 */
@Service
public class TenantService{
 private final UserRepository users; private final MembershipRepository memberships; private final WorkspaceRepository workspaces;
 public TenantService(UserRepository u,MembershipRepository m,WorkspaceRepository w){users=u;memberships=m;workspaces=w;}
 public Long currentUserId(){
   Object p=SecurityContextHolder.getContext().getAuthentication().getPrincipal();
   if(p instanceof Long id) return id;
   throw ApiException.unauthorized("Authentication required");
 }
 public User currentUser(){ return users.findById(currentUserId()).orElseThrow(()->ApiException.unauthorized("User not found")); }
 public Membership requireMembership(Long workspaceId){
   return memberships.findByWorkspaceIdAndUserId(workspaceId,currentUserId())
     .orElseThrow(()->ApiException.forbidden("You are not a member of this workspace"));
 }
 public Workspace requireWorkspace(Long workspaceId){
   requireMembership(workspaceId);
   return workspaces.findById(workspaceId).orElseThrow(()->ApiException.notFound("Workspace not found"));
 }
}
