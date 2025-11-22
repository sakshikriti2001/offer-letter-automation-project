package com.oit.skillportal.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.oit.skillportal.enums.CommonStatus;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import javax.persistence.*;
import java.util.List;

//@Data
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Entity
@Table


public class Menu {

	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Id
	private long id;
	
	@Column(unique = true,nullable = false)
	private String name;
	
	
	private String description;
	
	
	@Enumerated(EnumType.STRING)
	private CommonStatus status;
	
	@ManyToMany(cascade = CascadeType.PERSIST,mappedBy = "menus",fetch = FetchType.LAZY)
    @JsonIgnore
    private transient List<Role> roles ;
	
}
