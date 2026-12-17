package com.taskflow.model;
import jakarta.persistence.*;
import java.time.Instant;

@Entity @Table(name="attachments")
public class Attachment{
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="issue_id") private Issue issue;
 @Column(nullable=false) private String fileName;
 private String contentType;
 @Column(nullable=false) private long sizeBytes;
 @Lob private byte[] data;
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="uploaded_by_id") private User uploadedBy;
 @Column(nullable=false) private Instant createdAt=Instant.now();
 public Attachment(){} public Attachment(Issue i,String f,String c,byte[] d,User u){issue=i;fileName=f;contentType=c;data=d;sizeBytes=d==null?0:d.length;uploadedBy=u;}
 public Long getId(){return id;} public Issue getIssue(){return issue;} public String getFileName(){return fileName;}
 public String getContentType(){return contentType;} public long getSizeBytes(){return sizeBytes;} public byte[] getData(){return data;}
 public User getUploadedBy(){return uploadedBy;} public Instant getCreatedAt(){return createdAt;}
}
