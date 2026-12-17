package com.taskflow.model;
import jakarta.persistence.*;
import java.time.Instant;

@Entity @Table(name="labels")
public class Label{
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="workspace_id") private Workspace workspace;
 @Column(nullable=false) private String name;
 private String color="#8b5cf6";
 public Label(){} public Label(Workspace w,String n,String c){workspace=w;name=n;if(c!=null)color=c;}
 public Long getId(){return id;} public Workspace getWorkspace(){return workspace;} public String getName(){return name;} public String getColor(){return color;}
}
