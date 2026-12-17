package com.taskflow.service;
import com.taskflow.dto.Dtos.*; import com.taskflow.model.*; import com.taskflow.repository.*;
import com.taskflow.rules.IssueStatus;
import org.springframework.stereotype.Component;
import java.util.*;
@Component
public class Mapper{
 private final MembershipRepository memberships; private final ProjectRepository projects;
 private final IssueRepository issues; private final CommentRepository comments;
 public Mapper(MembershipRepository m,ProjectRepository p,IssueRepository i,CommentRepository c){
   memberships=m;projects=p;issues=i;comments=c; }
 public WorkspaceDto workspace(Membership m){
   Workspace w=m.getWorkspace();
   return new WorkspaceDto(w.getId(),w.getName(),w.getSlug(),m.getRole().name(),
     memberships.countByWorkspaceId(w.getId()),projects.countByWorkspaceId(w.getId()),w.getCreatedAt());
 }
 public MemberDto member(Membership m){
   return new MemberDto(m.getUser().getId(),m.getUser().getName(),m.getUser().getEmail(),m.getRole().name(),m.getJoinedAt());
 }
 public LabelDto label(Label l){ return new LabelDto(l.getId(),l.getName(),l.getColor()); }
 public ProjectDto project(Project p){
   return new ProjectDto(p.getId(),p.getName(),p.getKey(),p.getDescription(),p.getColor(),
     issues.countByProjectId(p.getId()),issues.countByProjectIdAndStatusNot(p.getId(),IssueStatus.DONE),p.getCreatedAt());
 }
 public IssueDto issue(Issue i){
   List<LabelDto> labels=i.getLabels().stream().sorted(Comparator.comparing(Label::getName)).map(this::label).toList();
   return new IssueDto(i.getId(),i.getProject().getId(),i.getProject().getKey(),i.getProject().getName(),i.getTitle(),i.getDescription(),
     i.getStatus().name(),i.getPriority().name(),
     i.getAssignee()==null?null:i.getAssignee().getId(),i.getAssignee()==null?null:i.getAssignee().getName(),
     i.getReporter().getId(),i.getReporter().getName(),i.getDueDate(),
     labels.stream().map(LabelDto::id).toList(),labels,comments.countByIssueId(i.getId()),
     i.getVersion(),i.getCreatedAt(),i.getUpdatedAt());
 }
 public CommentDto comment(Comment c){ return new CommentDto(c.getId(),c.getAuthor().getId(),c.getAuthor().getName(),c.getBody(),c.getCreatedAt()); }
 public AttachmentDto attachment(Attachment a){
   return new AttachmentDto(a.getId(),a.getFileName(),a.getContentType(),a.getSizeBytes(),a.getUploadedBy().getName(),a.getCreatedAt()); }
 public AuditDto audit(AuditLog a){ return new AuditDto(a.getId(),a.getAction(),a.getDetail(),a.getActor().getName(),a.getCreatedAt()); }
 public NotificationDto notification(Notification n){ return new NotificationDto(n.getId(),n.getTitle(),n.getBody(),n.isRead(),n.getCreatedAt()); }
}
