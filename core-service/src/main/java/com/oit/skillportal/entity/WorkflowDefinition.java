package com.oit.skillportal.entity;
import com.fasterxml.jackson.annotation.JsonBackReference;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import javax.persistence.*;
import java.util.List;


@Data
@Entity
@AllArgsConstructor
@NoArgsConstructor
public class WorkflowDefinition extends BaseEntity{
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private long id;
    private int level;
    @ManyToOne
    @JoinColumn(name = "workflow_id", referencedColumnName = "id")
    @JsonBackReference("workflow-definitions")
    private Workflow workflow;
    @ManyToOne
    @JoinColumn(name = "approver_id", referencedColumnName = "id")  // Now refer to approverId (same as employeeId)
    private Employee approver;
    @Column(name = "is_dependent", nullable = false)
    private boolean isDependent = Boolean.FALSE;
    private String nextWorkflowDefinationId;
    @OneToMany(mappedBy = "workflowDefinition", cascade = CascadeType.ALL)
    private List<WorkflowState> workflowStates;


}