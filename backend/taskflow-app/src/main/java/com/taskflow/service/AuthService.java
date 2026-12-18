package com.taskflow.service;
import com.taskflow.dto.Dtos.*; import com.taskflow.model.*; import com.taskflow.repository.*;
import com.taskflow.security.JwtService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import java.nio.charset.StandardCharsets; import java.security.*; import java.time.Instant; import java.time.temporal.ChronoUnit;
import java.util.*;
/**
 * JWT access tokens (15 min) + refresh-token rotation.
 * Refresh tokens are random, stored only as SHA-256 hashes, single-use: presenting one revokes it
 * and issues a new pair in the same family. Reusing an already-revoked token is treated as theft
 * and revokes every refresh token the user has.
 */
@Service
public class AuthService{
 private final UserRepository users; private final RefreshTokenRepository refreshTokens;
 private final PasswordEncoder encoder; private final JwtService jwt; private final long refreshDays;
 private final SecureRandom random=new SecureRandom();
 // Valid BCrypt hash of a throwaway value, only for timing equalisation above.
 private static final String DUMMY_HASH="$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy";
 public AuthService(UserRepository u,RefreshTokenRepository r,PasswordEncoder e,JwtService j,
                    @Value("${taskflow.refresh-token-days}") long refreshDays){
   users=u;refreshTokens=r;encoder=e;jwt=j;this.refreshDays=refreshDays; }
 public AuthResponse register(RegisterRequest req){
   String email=req.email().trim().toLowerCase(Locale.ROOT);
   // Generic message: do not confirm whether the email is already registered.
   if(users.existsByEmailIgnoreCase(email)) throw ApiException.conflict("Unable to create an account with this email. Try logging in instead.");
   User user=users.save(new User(req.name().trim(),email,encoder.encode(req.password())));
   return issue(user,UUID.randomUUID().toString());
 }
 public AuthResponse login(LoginRequest req){
   Optional<User> found=users.findByEmailIgnoreCase(req.email().trim());
   // Always run BCrypt (against a dummy hash for unknown emails) so response
   // timing does not reveal whether an account exists.
   String hash=found.map(User::getPasswordHash).orElse(DUMMY_HASH);
   boolean ok=encoder.matches(req.password(),hash);
   if(found.isEmpty()||!ok) throw ApiException.unauthorized("Invalid email or password");
   User user=found.get();
   return issue(user,UUID.randomUUID().toString());
 }
 public AuthResponse refresh(String raw){
   RefreshToken stored=refreshTokens.findByTokenHash(hash(raw))
     .orElseThrow(()->ApiException.unauthorized("Invalid refresh token"));
   if(stored.isRevoked()){
     // Reuse of a rotated/revoked token: possible theft — kill the whole session family for the user.
     refreshTokens.revokeAllForUser(stored.getUser().getId());
     throw ApiException.unauthorized("Refresh token reuse detected; all sessions revoked");
   }
   if(stored.getExpiresAt().isBefore(Instant.now())){
     stored.setRevoked(true); refreshTokens.save(stored);
     throw ApiException.unauthorized("Refresh token expired");
   }
   stored.setRevoked(true); refreshTokens.save(stored);
   User user=users.findById(stored.getUser().getId()).orElseThrow(()->ApiException.unauthorized("User not found"));
   return issue(user,stored.getFamilyId());
 }
 public void logout(String raw){
   refreshTokens.findByTokenHash(hash(raw)).ifPresent(t->{t.setRevoked(true);refreshTokens.save(t);});
 }
 private AuthResponse issue(User user,String familyId){
   byte[] bytes=new byte[48]; random.nextBytes(bytes);
   String raw=Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
   refreshTokens.save(new RefreshToken(user,hash(raw),familyId,Instant.now().plus(refreshDays,ChronoUnit.DAYS)));
   return new AuthResponse(jwt.issueAccessToken(user.getId(),user.getEmail()),raw,
     new UserDto(user.getId(),user.getName(),user.getEmail()));
 }
 static String hash(String raw){
   try{ byte[] d=MessageDigest.getInstance("SHA-256").digest(raw.getBytes(StandardCharsets.UTF_8));
     return HexFormat.of().formatHex(d);
   }catch(NoSuchAlgorithmException e){ throw new IllegalStateException(e); }
 }
}
