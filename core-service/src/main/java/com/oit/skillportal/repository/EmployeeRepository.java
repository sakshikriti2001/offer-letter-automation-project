package com.oit.skillportal.repository;


import com.oit.skillportal.entity.Employee;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface EmployeeRepository extends JpaRepository<Employee,String>,JpaSpecificationExecutor<Employee> {

	@Query("SELECT e FROM Employee e WHERE e.employeeId = :employeeId")
	Optional<Employee> findByEmployeeId(@Param("employeeId") String employeeId);

	List<Employee> findByEmailIgnoreCase(String email);
}
