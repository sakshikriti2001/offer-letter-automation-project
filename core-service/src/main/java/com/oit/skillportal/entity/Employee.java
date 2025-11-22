package com.oit.skillportal.entity;

import com.oit.skillportal.constants.EmployeeStatus;
import com.oit.skillportal.enums.CommonStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.Formula;
import org.hibernate.annotations.UpdateTimestamp;

import javax.persistence.*;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Entity
@Table
@Builder
public class Employee {

	@Id
	@Column(name = "id", unique = true)
	private String employeeId;

	@Column(nullable = false)
	private String firstName;

	@Column(nullable = true)
	private String middleName;

	@Column(nullable = false)
	private String lastName;

	@Column(unique = true, nullable = false)
	private String email;

	@Column(nullable = false)
	private String education;

	// @JsonFormat(shape=JsonFormat.Shape.STRING, pattern = "dd-MM-yyyy")
//	@Column(nullable = false)
	private Date dateOfBirth;

	@Column(nullable = true)
	private String phoneNumber;

	@Column(nullable = true)
	private String localAddress;

	@Column(nullable = true)
	private String permanentAddress;

	@Column(nullable = false)
	private String designation;

	@Column(nullable = false)
	private String reportingTo;

	@Column(nullable = false)
	private String departmentName;

	@Column(nullable = false)
	private int expAsOfInYears;

	@Column(nullable = false)
	private int expAsOfInMonths;

	@Column(nullable = false)
	private int expAtJoiningYears;
	@Column(nullable = false)
	private int expAtjoiningMonths;

	@Column(nullable = false)
	private Date dateOfJoin;

	@Column(nullable = true)
	private Date dateOfExit;

	@Column(nullable = false)
	private String resourceType;

	@OneToOne(cascade = CascadeType.ALL)
	@JoinColumn(name = "role_id", referencedColumnName = "id")
	private Role role;

	@Column(nullable = false)
	private String officeLocation;

	@Column(nullable = false)
	private String uploadPicture;

	@Column(nullable = false)
	private String uploadResume;

	@Column(nullable = false)
	private Long deployable;

	@Column(nullable = false)
	private Long ga;

	@Column(nullable = false)
	private Long oh;

	@Column(nullable = false)
	private Date effectiveDate;

	private Long completedProjects = Long.valueOf(0);
	private Long onGoingProjects = Long.valueOf(0);

	@Formula("100-deployable")
	private Long percentAllocation;

	@Formula("deployable*8/100")
	private Long availableTimeHrs;

	@Formula("8-(deployable*8/100)")
	private Long allocatedTimeHrs;

	private EmployeeStatus status = EmployeeStatus.ACTIVE;

	private CommonStatus dbStatus = CommonStatus.ACTIVE;

	// certifications set

	@OneToMany(targetEntity = EmployeeCertificate.class, orphanRemoval = true, cascade = CascadeType.ALL, fetch = FetchType.LAZY)
	@JoinColumn(name = "employee_id", referencedColumnName = "id")
	private List<EmployeeCertificate> certificates = new ArrayList<>();

	@CreationTimestamp
	@Column(updatable = false)
	private Date createdOn;

	@UpdateTimestamp
	private Date updatedOn;



	public Employee(String e1, String mail, String first, String last) {
	}

	public Employee(String l1, String approver, String mail) {
	}
}