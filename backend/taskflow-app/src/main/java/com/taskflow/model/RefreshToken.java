package com.taskflow.model;
import jakarta.persistence.*;
import java.time.Instant;

@Entity @Table(name="refresh_tokens")
public class RefreshToken{
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="user_id") private User user;
 @Column(nullable=false,unique=true,length=128) private String tokenHash;
 @Column(nullable=false,length=64) private String familyId;
 @Column(nullable=false) private Instant expiresAt;
 @Column(nullable=false) private boolean revoked=false;
 @Column(nullable=false) private Instant createdAt=Instant.now();
 public RefreshToken(){} public RefreshToken(User u,String h,String f,Instant e){user=u;tokenHash=h;familyId=f;expiresAt=e;}
 public Long getId(){return id;} public User getUser(){return user;} public String getTokenHash(){return tokenHash;}
 public String getFamilyId(){return familyId;} public Instant getExpiresAt(){return expiresAt;}
 public boolean isRevoked(){return revoked;} public void setRevoked(boolean r){revoked=r;}
}
