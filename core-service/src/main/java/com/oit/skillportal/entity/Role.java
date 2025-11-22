package com.oit.skillportal.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.oit.skillportal.enums.CommonStatus;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import javax.persistence.*;
import java.util.Date;
import java.util.List;

@Builder
//@Data
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Entity

public class Role {

	
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Id
	private Long id;
	//role name SuperAdmin,admin,manager etc
	@NonNull
	private String name;
	
	private String description;
	
	@ManyToMany(fetch= FetchType.EAGER,cascade=CascadeType.PERSIST)
	@JoinTable(name="role_menu",
			uniqueConstraints = {@UniqueConstraint(columnNames={"role_id", "menu_id"})},
			joinColumns = {@JoinColumn(name = "role_id",referencedColumnName = "id")},
			 inverseJoinColumns = {@JoinColumn(name = "menu_id",referencedColumnName = "id")})
	   
	@JsonIgnore
	private List<Menu> menus;
  
	
	private CommonStatus status=CommonStatus.ACTIVE;
	
	@CreationTimestamp
	@Column(updatable = false)
	private Date createdOn ;
	
	
	@UpdateTimestamp 
	private Date updatedOn ;
}