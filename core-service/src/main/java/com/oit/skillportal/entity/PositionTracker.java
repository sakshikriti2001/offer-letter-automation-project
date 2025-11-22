package com.oit.skillportal.entity;

import com.oit.skillportal.enums.CommonStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import javax.persistence.*;
import java.util.Date;

@Data   // Lombok will generate getters & setters
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Entity
@Table(name = "position_tracker", schema = "skill_portal_dev")
public class PositionTracker {

    /**
     *
     */
    private static final long serialVersionUID = 6159677045704800020L;

    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Id
    private long id;

    private String jobId;

    private String positionRequestId;

    private String skills;

    private double minYear;

    private double maxYear;

    private double durationInMonths;


    @Column(nullable = true)
    private Date expectedJoiningDate;

    @Column(nullable = true)
    private Date actualJoiningDate;

    @Column(nullable = true)
    private Date tentativeJoiningDate;

    @Column(nullable = true)
    private Date createdDate;

    private String shiftStartTime;

    private int noOfPosition;

    @Column(length=99999999)
    private String textJD;

    private String project;

    private String remark;

    private CommonStatus status;

    private String location;

    private String workingModelType;

    private String employeeType;

    private String projectManager;

    private Double budget;

    private Long percentageRequired;

    private String designation;

    private String positionTrackerStatus;

    @CreationTimestamp
    @Column(updatable = false)
    private Date createdOn ;


    @UpdateTimestamp
    private Date updatedOn ;

//	@OneToMany(targetEntity =PositionTrackerOfferedCandidateHistory.class,cascade  = CascadeType.ALL,orphanRemoval = true,
//		       fetch = FetchType.LAZY)
//	@JoinColumn( name = "positionTracker_ID", referencedColumnName = "job_id")
//	private List<PositionTrackerOfferedCandidateHistory> offeredCandidateHistoryList=new ArrayList<>() ;

}
