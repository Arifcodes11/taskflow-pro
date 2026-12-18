package com.taskflow.security;
import io.jsonwebtoken.*; import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value; import org.springframework.stereotype.Service;
import javax.crypto.SecretKey; import java.nio.charset.StandardCharsets; import java.util.Date;
@Service
public class JwtService{
 private final SecretKey key; private final long accessMs;
 public JwtService(@Value("${taskflow.jwt-secret}") String secret,@Value("${taskflow.access-token-ms}") long accessMs){
   // Fail fast: HS256 needs a strong secret; a short/default one must never sign prod tokens.
   if(secret==null||secret.getBytes(StandardCharsets.UTF_8).length<32)
     throw new IllegalStateException("JWT_SECRET must be set to at least 32 bytes");
   this.key=Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8)); this.accessMs=accessMs; }
 public String issueAccessToken(Long userId,String email){
   InstantNow n=new InstantNow();
   return Jwts.builder().subject(String.valueOf(userId)).claim("email",email)
     .issuedAt(n.date).expiration(new Date(n.date.getTime()+accessMs)).signWith(key).compact(); }
 public Long parseUserId(String token){
   Claims c=Jwts.parser().verifyWith(key).build().parseSignedClaims(token).getPayload();
   return Long.valueOf(c.getSubject()); }
 private record InstantNow(Date date){ InstantNow(){this(new Date());} }
}
