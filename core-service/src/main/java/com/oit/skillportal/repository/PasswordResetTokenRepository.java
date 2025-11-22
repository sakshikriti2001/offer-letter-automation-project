package com.oit.skillportal.repository;


import com.oit.skillportal.entity.PasswordResetToken;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import javax.transaction.Transactional;
import java.util.Optional;

public interface PasswordResetTokenRepository extends JpaRepository<PasswordResetToken, Long> {

    @Modifying
    @Query("UPDATE PasswordResetToken t SET t.used = true WHERE t.employee.employeeId = ?1 AND t.used = false")
    void invalidateTokensByEmployeeId(String employeeId);

    Optional<PasswordResetToken> findByToken(String token);
    @Modifying
    @Transactional
    @Query(value = "UPDATE password_reset_tokens t " +
            "INNER JOIN employee e ON t.employee_id = e.id " +
            "SET t.used = 1 " +
            "WHERE LOWER(e.email) = LOWER(:email) AND t.used = 0",
            nativeQuery = true)
    void invalidateTokensByEmail(@Param("email") String email);

    PasswordResetToken findTopByEmployee_EmailOrderByCreatedAtDesc(String email);


}
