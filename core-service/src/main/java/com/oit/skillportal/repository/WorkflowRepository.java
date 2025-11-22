package com.oit.skillportal.repository;

import com.oit.skillportal.entity.Workflow;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface WorkflowRepository extends JpaRepository<Workflow, Long> {

    Page<Workflow> findByNameContainingIgnoreCase(String name, Pageable pageable);

}
