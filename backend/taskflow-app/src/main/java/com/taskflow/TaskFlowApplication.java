package com.taskflow;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.scheduling.annotation.EnableScheduling;
import java.net.URI;
@SpringBootApplication @EnableCaching @EnableScheduling
public class TaskFlowApplication{
 public static void main(String[] args){ applyDatabaseUrl(); SpringApplication.run(TaskFlowApplication.class,args); }
 /** Accept Heroku/Neon style DATABASE_URL=postgresql://user:pass@host:port/db?sslmode=require */
 static void applyDatabaseUrl(){
   String url=System.getenv("DATABASE_URL");
   if(url==null||url.isBlank()||System.getenv("DB_URL")!=null) return;
   try{
     URI u=URI.create(url);
     String userInfo=u.getUserInfo(); if(userInfo==null) return;
     String[] parts=userInfo.split(":",2);
     StringBuilder jdbc=new StringBuilder("jdbc:postgresql://").append(u.getHost());
     if(u.getPort()>0) jdbc.append(":").append(u.getPort());
     jdbc.append(u.getPath());
     if(u.getQuery()!=null) jdbc.append("?").append(u.getQuery());
     System.setProperty("DB_URL",jdbc.toString());
     System.setProperty("DB_USERNAME",parts[0]);
     if(parts.length>1) System.setProperty("DB_PASSWORD",parts[1]);
   }catch(Exception ignored){ /* fall back to H2/defaults */ }
 }
}
