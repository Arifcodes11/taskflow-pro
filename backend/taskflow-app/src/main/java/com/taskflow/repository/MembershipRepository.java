package com.taskflow.repository;
import com.taskflow.model.*;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*; import com.taskflow.rules.Role;
public interface MembershipRepository extends JpaRepository<Membership,Long>{ Optional<Membership> findByWorkspaceIdAndUserId(Long w,Long u); List<Membership> findByUserIdOrderByJoinedAtAsc(Long u); List<Membership> findByWorkspaceIdOrderByJoinedAtAsc(Long w); long countByWorkspaceId(Long w); long countByWorkspaceIdAndRole(Long w,Role r); boolean existsByWorkspaceIdAndUserId(Long w,Long u); }
