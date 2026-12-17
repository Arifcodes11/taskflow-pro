package com.taskflow.repository;
import com.taskflow.model.*;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;
public interface CommentRepository extends JpaRepository<Comment,Long>{ List<Comment> findByIssueIdOrderByCreatedAtAsc(Long i); long countByIssueId(Long i); void deleteByIssueId(Long i); }
