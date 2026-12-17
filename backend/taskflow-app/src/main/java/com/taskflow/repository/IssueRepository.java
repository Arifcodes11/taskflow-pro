package com.taskflow.repository;
import com.taskflow.model.*;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*; import java.time.Instant; import com.taskflow.rules.*;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
public interface IssueRepository extends JpaRepository<Issue,Long>, JpaSpecificationExecutor<Issue>{
 Optional<Issue> findByIdAndWorkspaceId(Long id,Long w);
 long countByWorkspaceId(Long w); long countByWorkspaceIdAndStatus(Long w,IssueStatus s);
 long countByWorkspaceIdAndPriority(Long w,Priority p);
 long countByProjectId(Long p); long countByProjectIdAndStatusNot(Long p,IssueStatus s);
 long countByWorkspaceIdAndStatusNotAndDueDateBefore(Long w,IssueStatus s,Instant t);
 List<Issue> findByProjectId(Long p);
}
