package com.taskflow.model;
import jakarta.persistence.*;
import java.time.Instant;

@Entity @Table(name="email_outbox")
public class EmailOutbox{
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @Column(nullable=false) private String recipient;
 @Column(nullable=false) private String subject;
 @Column(columnDefinition="TEXT") private String body;
 @Column(nullable=false) private String type;
 @Column(nullable=false) private String status="PENDING";
 @Column(nullable=false) private int attempts=0;
 @Column(nullable=false) private Instant nextAttemptAt=Instant.now();
 @Column(nullable=false) private Instant createdAt=Instant.now();
 private Instant sentAt;
 public EmailOutbox(){} public EmailOutbox(String r,String s,String b,String t){recipient=r;subject=s;body=b;type=t;}
 public Long getId(){return id;} public String getRecipient(){return recipient;} public String getSubject(){return subject;}
 public String getBody(){return body;} public String getType(){return type;} public String getStatus(){return status;}
 public void setStatus(String s){status=s;} public int getAttempts(){return attempts;} public void setAttempts(int a){attempts=a;}
 public Instant getNextAttemptAt(){return nextAttemptAt;} public void setNextAttemptAt(Instant i){nextAttemptAt=i;}
 public Instant getSentAt(){return sentAt;} public void setSentAt(Instant i){sentAt=i;} public Instant getCreatedAt(){return createdAt;}
}
