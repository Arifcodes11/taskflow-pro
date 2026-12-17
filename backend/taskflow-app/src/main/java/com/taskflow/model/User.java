package com.taskflow.model;
import jakarta.persistence.*;
import java.time.Instant;

@Entity @Table(name="users")
public class User{
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @Column(nullable=false) private String name;
 @Column(nullable=false,unique=true) private String email;
 @Column(nullable=false) private String passwordHash;
 @Column(nullable=false) private Instant createdAt=Instant.now();
 public User(){} public User(String n,String e,String p){name=n;email=e;passwordHash=p;}
 public Long getId(){return id;} public String getName(){return name;} public String getEmail(){return email;}
 public String getPasswordHash(){return passwordHash;} public Instant getCreatedAt(){return createdAt;}
 public void setName(String n){name=n;}
}
