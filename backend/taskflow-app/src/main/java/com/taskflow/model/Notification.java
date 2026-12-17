package com.taskflow.model;
import jakarta.persistence.*;
import java.time.Instant;

@Entity @Table(name="notifications")
public class Notification{
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="user_id") private User user;
 @Column(nullable=false) private String title;
 @Column(length=2000) private String body;
 @Column(name="is_read",nullable=false) private boolean read=false;
 @Column(nullable=false) private Instant createdAt=Instant.now();
 public Notification(){} public Notification(User u,String t,String b){user=u;title=t;body=b;}
 public Long getId(){return id;} public User getUser(){return user;} public String getTitle(){return title;}
 public String getBody(){return body;} public boolean isRead(){return read;} public void setRead(boolean r){read=r;} public Instant getCreatedAt(){return createdAt;}
}
