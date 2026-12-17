package com.taskflow.model;
import jakarta.persistence.*;
import java.time.Instant;

@Entity @Table(name="comments")
public class Comment{
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="issue_id") private Issue issue;
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="author_id") private User author;
 @Column(columnDefinition="TEXT",nullable=false) private String body;
 @Column(nullable=false) private Instant createdAt=Instant.now();
 public Comment(){} public Comment(Issue i,User a,String b){issue=i;author=a;body=b;}
 public Long getId(){return id;} public Issue getIssue(){return issue;} public User getAuthor(){return author;}
 public String getBody(){return body;} public Instant getCreatedAt(){return createdAt;}
}
