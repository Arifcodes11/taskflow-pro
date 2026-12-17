package com.taskflow.model;
import jakarta.persistence.*;
import java.time.Instant;

@Entity @Table(name="projects")
public class Project{
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="workspace_id") private Workspace workspace;
 @Column(nullable=false) private String name;
 @Column(name="project_key",nullable=false) private String key;
 @Column(length=2000) private String description;
 private String color="#6366f1";
 @Column(nullable=false) private Instant createdAt=Instant.now();
 public Project(){} public Project(Workspace w,String n,String k,String d,String c){workspace=w;name=n;key=k;description=d;if(c!=null)color=c;}
 public Long getId(){return id;} public Workspace getWorkspace(){return workspace;} public String getName(){return name;}
 public String getKey(){return key;} public String getDescription(){return description;} public String getColor(){return color;}
 public Instant getCreatedAt(){return createdAt;}
 public void setName(String n){name=n;} public void setKey(String k){key=k;} public void setDescription(String d){description=d;} public void setColor(String c){color=c;}
}
