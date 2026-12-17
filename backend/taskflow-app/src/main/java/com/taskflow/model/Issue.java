package com.taskflow.model;
import jakarta.persistence.*;
import java.time.Instant;
import com.taskflow.rules.*; import java.util.*;
@Entity @Table(name="issues")
public class Issue{
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="workspace_id") private Workspace workspace;
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="project_id") private Project project;
 @Column(nullable=false) private String title;
 @Column(columnDefinition="TEXT") private String description;
 @Enumerated(EnumType.STRING) @Column(nullable=false) private IssueStatus status=IssueStatus.TODO;
 @Enumerated(EnumType.STRING) @Column(nullable=false) private Priority priority=Priority.MEDIUM;
 @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="assignee_id") private User assignee;
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="reporter_id") private User reporter;
 private Instant dueDate;
 @ManyToMany(fetch=FetchType.LAZY) @JoinTable(name="issue_labels",joinColumns=@JoinColumn(name="issue_id"),inverseJoinColumns=@JoinColumn(name="label_id"))
 private Set<Label> labels=new HashSet<>();
 @Version private Long version;
 @Column(nullable=false) private Instant createdAt=Instant.now();
 @Column(nullable=false) private Instant updatedAt=Instant.now();
 public Issue(){}
 public Issue(Workspace w,Project p,String t,User reporter){workspace=w;project=p;title=t;this.reporter=reporter;}
 @PreUpdate void touch(){updatedAt=Instant.now();}
 public Long getId(){return id;} public Workspace getWorkspace(){return workspace;} public Project getProject(){return project;}
 public String getTitle(){return title;} public void setTitle(String t){title=t;}
 public String getDescription(){return description;} public void setDescription(String d){description=d;}
 public IssueStatus getStatus(){return status;} public void setStatus(IssueStatus s){status=s;}
 public Priority getPriority(){return priority;} public void setPriority(Priority p){priority=p;}
 public User getAssignee(){return assignee;} public void setAssignee(User u){assignee=u;}
 public User getReporter(){return reporter;} public Instant getDueDate(){return dueDate;} public void setDueDate(Instant d){dueDate=d;}
 public Set<Label> getLabels(){return labels;} public void setLabels(Set<Label> l){labels=l;}
 public Long getVersion(){return version;} public Instant getCreatedAt(){return createdAt;} public Instant getUpdatedAt(){return updatedAt;}
}
