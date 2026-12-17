package com.taskflow.repository;
import com.taskflow.model.*;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;
public interface AttachmentRepository extends JpaRepository<Attachment,Long>{ List<Attachment> findByIssueIdOrderByCreatedAtAsc(Long i); Optional<Attachment> findByIdAndIssueId(Long id,Long issueId); void deleteByIssueId(Long i); }
