package com.taskflow.repository;
import com.taskflow.model.*;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*; import org.springframework.data.jpa.repository.*; import org.springframework.data.repository.query.Param;
public interface RefreshTokenRepository extends JpaRepository<RefreshToken,Long>{ Optional<RefreshToken> findByTokenHash(String h); @Modifying @org.springframework.transaction.annotation.Transactional @Query("update RefreshToken r set r.revoked=true where r.user.id=:uid") int revokeAllForUser(@Param("uid") Long uid); }
