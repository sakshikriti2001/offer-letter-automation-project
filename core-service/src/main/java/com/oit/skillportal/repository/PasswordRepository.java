package com.oit.skillportal.repository;

import com.oit.skillportal.entity.Password;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface PasswordRepository extends JpaRepository<Password, Long> {
    Optional<Password> findFirstByOrderByCreatedAtDesc();
    Optional<Password> findByName(String name);


}
