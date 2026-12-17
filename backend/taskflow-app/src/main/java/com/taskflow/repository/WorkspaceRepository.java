package com.taskflow.repository;
import com.taskflow.model.*;
import org.springframework.data.jpa.repository.JpaRepository;
public interface WorkspaceRepository extends JpaRepository<Workspace,Long>{ boolean existsBySlug(String slug); }
