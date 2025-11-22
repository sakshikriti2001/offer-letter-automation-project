package com.oit.skillportal.entity;

import com.oit.skillportal.enums.CommonStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import javax.persistence.*;
import java.util.Date;

@Data
@Entity
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Table
public class EmployeeCertificate {

	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Id
	private Long id;

	@Column(nullable = false)
	private String certificateName;

	private Date certificateDate;

	@Column( nullable = false)
	private String organizationName;

	@Column( nullable = false)
	private String grade;

	private boolean doesNotExpire=false;

	private String uploadFile;

	private Date endDate;

	@Enumerated(EnumType.STRING)
	private CommonStatus status=CommonStatus.ACTIVE;


}