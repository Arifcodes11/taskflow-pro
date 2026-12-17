package com.taskflow.model;
import jakarta.persistence.*;
import java.time.Instant;

@Entity @Table(name="workspaces")
public class Workspace{
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @Column(nullable=false) private String name;
 @Column(nullable=false,unique=true) private String slug;
 @Column(nullable=false) private Instant createdAt=Instant.now();
 public Workspace(){} public Workspace(String n,String s){name=n;slug=s;}
 public Long getId(){return id;} public String getName(){return name;} public String getSlug(){return slug;}
 public Instant getCreatedAt(){return createdAt;} public void setName(String n){name=n;}
}
