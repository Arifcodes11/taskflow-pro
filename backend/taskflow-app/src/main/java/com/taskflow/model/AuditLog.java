package com.taskflow.model;
import jakarta.persistence.*;
import java.time.Instant;

@Entity @Table(name="audit_logs")
public class AuditLog{
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="workspace_id") private Workspace workspace;
 @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="issue_id") private Issue issue;
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="actor_id") private User actor;
 @Column(nullable=false) private String action;
 @Column(length=2000) private String detail;
 @Column(nullable=false) private Instant createdAt=Instant.now();
 public AuditLog(){} public AuditLog(Workspace w,Issue i,User a,String act,String d){workspace=w;issue=i;actor=a;action=act;detail=d;}
 public Long getId(){return id;} public Workspace getWorkspace(){return workspace;} public Issue getIssue(){return issue;}
 public User getActor(){return actor;} public String getAction(){return action;} public String getDetail(){return detail;} public Instant getCreatedAt(){return createdAt;}
}
