package com.taskflow.repository;
import com.taskflow.model.*;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*; import org.springframework.data.domain.*;
public interface AuditLogRepository extends JpaRepository<AuditLog,Long>{ Page<AuditLog> findByWorkspaceIdOrderByCreatedAtDesc(Long w,Pageable p); List<AuditLog> findByIssueIdOrderByCreatedAtDesc(Long i); List<AuditLog> findTop10ByWorkspaceIdOrderByCreatedAtDesc(Long w); void deleteByIssueId(Long i); }
