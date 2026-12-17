package com.taskflow.model;
import jakarta.persistence.*;
import java.time.Instant;
import com.taskflow.rules.Role;
@Entity @Table(name="memberships",uniqueConstraints=@UniqueConstraint(columnNames={"workspace_id","user_id"}))
public class Membership{
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="workspace_id") private Workspace workspace;
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="user_id") private User user;
 @Enumerated(EnumType.STRING) @Column(nullable=false) private Role role;
 @Column(nullable=false) private Instant joinedAt=Instant.now();
 public Membership(){} public Membership(Workspace w,User u,Role r){workspace=w;user=u;role=r;}
 public Long getId(){return id;} public Workspace getWorkspace(){return workspace;} public User getUser(){return user;}
 public Role getRole(){return role;} public void setRole(Role r){role=r;} public Instant getJoinedAt(){return joinedAt;}
}
