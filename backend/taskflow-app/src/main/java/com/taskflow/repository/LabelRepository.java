package com.taskflow.repository;
import com.taskflow.model.*;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;
public interface LabelRepository extends JpaRepository<Label,Long>{ List<Label> findByWorkspaceIdOrderByNameAsc(Long w); Optional<Label> findByIdAndWorkspaceId(Long id,Long w); List<Label> findByIdInAndWorkspaceId(Collection<Long> ids,Long w); }
