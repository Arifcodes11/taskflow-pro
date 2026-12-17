package com.taskflow.service;
import com.taskflow.dto.Dtos.*; import com.taskflow.model.*; import com.taskflow.repository.*;
import com.taskflow.rules.*;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.Instant; import java.util.*;
/**
 * Cached read models. Default cache is in-memory (zero-config local); with CACHE_TYPE=redis +
 * REDIS_URL the same @Cacheable entries live in Upstash Redis. Writes evict via @CacheEvict.
 */
@Service
public class WorkspaceQueryService{
 private final ProjectRepository projects; private final IssueRepository issues;
 private final AuditLogRepository audit; private final Mapper mapper;
 public WorkspaceQueryService(ProjectRepository p,IssueRepository i,AuditLogRepository a,Mapper m){
   projects=p;issues=i;audit=a;mapper=m; }
 @Cacheable(value="taskflow:projects",key="#workspaceId")
 @Transactional(readOnly=true)
 public List<ProjectDto> projects(Long workspaceId){
   return projects.findByWorkspaceIdOrderByCreatedAtAsc(workspaceId).stream().map(mapper::project).toList();
 }
 @Cacheable(value="taskflow:dashboard",key="#workspaceId")
 @Transactional(readOnly=true)
 public DashboardDto dashboard(Long workspaceId){
   Map<String,Long> byStatus=new LinkedHashMap<>(); Map<String,Long> byPriority=new LinkedHashMap<>();
   for(IssueStatus s:IssueStatus.values()) byStatus.put(s.name(),issues.countByWorkspaceIdAndStatus(workspaceId,s));
   for(Priority p:Priority.values()) byPriority.put(p.name(),issues.countByWorkspaceIdAndPriority(workspaceId,p));
   long total=issues.countByWorkspaceId(workspaceId);
   long done=byStatus.get(IssueStatus.DONE.name());
   long overdue=issues.countByWorkspaceIdAndStatusNotAndDueDateBefore(workspaceId,IssueStatus.DONE,Instant.now());
   List<AuditDto> recent=audit.findTop10ByWorkspaceIdOrderByCreatedAtDesc(workspaceId).stream().map(mapper::audit).toList();
   return new DashboardDto(projects.countByWorkspaceId(workspaceId),total,total-done,done,overdue,byStatus,byPriority,recent);
 }
}
