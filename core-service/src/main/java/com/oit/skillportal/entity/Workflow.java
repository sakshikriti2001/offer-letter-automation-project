package com.oit.skillportal.entity;

import com.fasterxml.jackson.annotation.JsonManagedReference;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import javax.persistence.*;
import java.util.List;
import java.util.Optional;

@Data
@Entity
@AllArgsConstructor
@NoArgsConstructor
public class Workflow extends BaseEntity{
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private long id;
    private String name;
    private String description;
    private boolean isActive;

    @OneToMany(mappedBy = "workflow")
    @JsonManagedReference("workflow-definitions")
    private List<WorkflowDefinition> workflowDefinations;

    @OneToMany(mappedBy = "workflow", cascade = CascadeType.ALL)
    @JsonManagedReference("workflow-states")
    private List<WorkflowState> workflowStates;


    // Helper method to get L1 approver's employeeId (level = 1)
    public Optional<String> getL1Approver() {
        return workflowDefinations.stream()
                .filter(def -> def.getLevel() == 1)
                .map(def -> def.getApprover().getEmployeeId())
                .findFirst();
    }
//public Optional<String> getL2ApproverId() {
//    return workflowDefinations.stream()
//            .filter(def -> def.getLevel() == 2)
//            .map(def -> def.getApprover().getEmployeeId())
//            .findFirst();
//}

    // Returns Employee object of L2 approver
    public Employee getL2Approver() {
        return workflowDefinations.stream()
                .filter(def -> def.getLevel() == 2)
                .map(WorkflowDefinition::getApprover) // get Employee object
                .findFirst()
                .orElseThrow(() -> new RuntimeException("L2 approver not found"));
    }

}
