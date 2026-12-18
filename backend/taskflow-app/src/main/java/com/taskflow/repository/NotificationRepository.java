package com.taskflow.repository;
import com.taskflow.model.*;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;
public interface NotificationRepository extends JpaRepository<Notification,Long>{ List<Notification> findByUserIdOrderByCreatedAtDesc(Long u,Pageable pageable); Optional<Notification> findByIdAndUserId(Long id,Long u); }
