package com.taskflow.model;
import jakarta.persistence.*;
import java.time.Instant;
import com.taskflow.rules.Role;
@Entity @Table(name="invitations")
public class Invitation{
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="workspace_id") private Workspace workspace;
 @Column(nullable=false) private String email;
 @Enumerated(EnumType.STRING) @Column(nullable=false) private Role role;
 @Column(nullable=false,unique=true) private String token;
 @Column(nullable=false) private String status="PENDING";
 @Column(nullable=false) private Instant expiresAt;
 @Column(nullable=false) private Instant createdAt=Instant.now();
 public Invitation(){} public Invitation(Workspace w,String e,Role r,String t,Instant exp){workspace=w;email=e;role=r;token=t;expiresAt=exp;}
 public Long getId(){return id;} public Workspace getWorkspace(){return workspace;} public String getEmail(){return email;}
 public Role getRole(){return role;} public String getToken(){return token;} public String getStatus(){return status;}
 public void setStatus(String s){status=s;} public Instant getExpiresAt(){return expiresAt;}
}
