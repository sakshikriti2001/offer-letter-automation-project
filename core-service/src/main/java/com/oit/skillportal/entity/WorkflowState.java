package com.oit.skillportal.entity;

import com.fasterxml.jackson.annotation.JsonBackReference;
import com.oit.skillportal.constants.WorkflowStatus;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import javax.persistence.*;
import java.time.LocalDate;


@Entity
@NoArgsConstructor
@AllArgsConstructor
@Data
public class WorkflowState extends BaseEntity{
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "workflow_state_id", nullable = false)
    private String workflowStateId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "workflow_id", referencedColumnName = "id")
    @JsonBackReference("workflow-states")
    private Workflow workflow;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "workflow_definition_id", referencedColumnName = "id")
    private WorkflowDefinition workflowDefinition;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "offer_id", referencedColumnName = "id")
    private Offer offer;

    @Column(name = "previous_state_id")
    private String previousStateId;

    @Column(name = "next_state_id")
    private String nextStateId;

    @Column(name = "is_approved")
    private String isApproved;

    @Column(name = "approval_date")
    private LocalDate approvalDate;

    private String comment;

//    @Enumerated(EnumType.STRING)
//    @Column(name = "status")
//    private WorkflowStatus status;

    @Column(name = "status")
    @Convert(converter = WorkflowStatusConverter.class)
    private WorkflowStatus status;


    @Column(name = "level")
    private Integer level;

//    @Column(name = "stage")
//    private int stage;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "approver_id", referencedColumnName = "id")
    private Employee approver;





}
