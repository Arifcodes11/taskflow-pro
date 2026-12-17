package com.taskflow.repository;
import com.taskflow.model.*;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*; import java.time.Instant;
public interface EmailOutboxRepository extends JpaRepository<EmailOutbox,Long>{ List<EmailOutbox> findTop50ByStatusAndNextAttemptAtLessThanEqualOrderByCreatedAtAsc(String s,Instant t); }
