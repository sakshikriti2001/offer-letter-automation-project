package com.oit.skillportal.repository;

import com.oit.skillportal.entity.WorkflowDefinition;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface WorkflowDefinitionRepository extends JpaRepository<WorkflowDefinition, Long> {


    List<WorkflowDefinition> findByWorkflow_Id(long workflowId);

    @Query(value = "SELECT * FROM workflow_definition " +
            "WHERE workflow_id = :workflowId " +
            "AND level = :level " +
            "AND approver_id = (SELECT id FROM employee WHERE employee_id = :approverId)",
            nativeQuery = true)
    Optional<WorkflowDefinition> findByWorkflowIdAndLevelAndApproverEmployeeIdNative(
            @Param("workflowId") Long workflowId,
            @Param("level") int level,
            @Param("approverId") String approverId);

}