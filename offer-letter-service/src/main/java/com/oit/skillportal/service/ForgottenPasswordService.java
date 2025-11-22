package com.oit.skillportal.service;

import com.oit.skillportal.constants.AuditActionType;
import com.oit.skillportal.constants.PasswordConstants;
import com.oit.skillportal.entity.AuditLog;
import com.oit.skillportal.entity.Employee;
import com.oit.skillportal.entity.Password;
import com.oit.skillportal.entity.PasswordResetToken;
import com.oit.skillportal.exception.ResourceNotFoundException;
import com.oit.skillportal.repository.AuditLogRepository;
import com.oit.skillportal.repository.EmployeeRepository;
import com.oit.skillportal.repository.PasswordRepository;
import com.oit.skillportal.repository.PasswordResetTokenRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static com.oit.skillportal.utility.JwtUtil.decrypt;
import static com.oit.skillportal.utility.JwtUtil.encrypt;

@Service
@RequiredArgsConstructor
@Slf4j
@Profile("!dev")
public class ForgottenPasswordService {

    @Value("${spring.reset.base.url}")
    private String resetBaseUrl;

    @Value("${spring.mail.from}")
    private String fromEmail;


    private final EmployeeRepository employeeRepository;
    private final PasswordResetTokenRepository tokenRepository;
    private final AuditLogRepository auditLogRepository;
    private final JavaMailSender mailSender;
    private final PasswordRepository passwordRepository;

    @Transactional
    public void initiateForgotPasswordByEmail(String email, String loginUser) {
        log.info("Initiating forgot password process for email={}, initiatedBy={}", email, loginUser);

        // fetch employees by email (ignore case)
        List<Employee> employees = employeeRepository.findByEmailIgnoreCase(email);

        if (employees.isEmpty()) {
            log.error("Employee not found for email={}", email);
            throw new ResourceNotFoundException("Employee", "email", email);
        }

        // if multiple, pick the latest created employee
        employees.sort(Comparator.comparing(Employee::getCreatedOn).reversed());
        Employee employee = employees.get(0);

        log.debug("Employee fetched successfully: id={}, email={}", employee.getEmployeeId(), employee.getEmail());

        // Optional: rate limiting (last token created within 1 min)
        PasswordResetToken lastToken = tokenRepository.findTopByEmployee_EmailOrderByCreatedAtDesc(email);
        if (lastToken != null && lastToken.getCreatedAt().isAfter(LocalDateTime.now().minusMinutes(1))) {
            log.warn("Password reset request throttled for email={}", email);
            return; // silently exit, still pretend success in controller
        }

        // invalidate previous tokens
        tokenRepository.invalidateTokensByEmail(email);
        log.info("Invalidated existing password reset tokens for email={}", email);

        // create new token
        String tokenValue = UUID.randomUUID().toString().replace("-", "");
        PasswordResetToken token = PasswordResetToken.builder()
                .employee(employee)
                .token(tokenValue)
                .expiryDate(LocalDateTime.now().plusMinutes(15))
                .used(false)
                .createdAt(LocalDateTime.now())
                .build();

        tokenRepository.save(token);

        log.info("New password reset token created for email={} with expiry={}", email, token.getExpiryDate());

        try {
            // send reset email
            sendPasswordResetEmail(employee.getEmail(), tokenValue, loginUser);
            log.info("Password reset email sent successfully to {}", employee.getEmail());
        } catch (Exception ex) {
            log.error("Failed to send password reset email to {}. Error: {}", employee.getEmail(), ex.getMessage(), ex);
            throw ex;
        }

        // audit
        logAudit(employee.getEmployeeId(), AuditActionType.UPDATE, "Password reset email sent.", loginUser);
        log.debug("Audit log recorded for password reset request. employeeId={}, initiatedBy={}", employee.getEmployeeId(), loginUser);

        log.info("Forgot password process completed for email={}, initiatedBy={}", email, loginUser);
    }





    @Transactional
    public void resetPassword(String tokenValue, String newPassword, String confirmPassword, String loginUser) throws Exception {
        PasswordResetToken resetToken = validateToken(tokenValue, loginUser);

        if (!newPassword.equals(confirmPassword)) {
            throw new IllegalArgumentException("Passwords do not match");
        }

        Optional<Password> existingPasswordOpt = passwordRepository.findByName(PasswordConstants.ENCRYPTION_KEY.getName());
        if (existingPasswordOpt.isEmpty()) {
            log.error("No password found for validation.");
            throw new Exception("No password found for validation.");
        }

        Optional<Password> existingPassword = passwordRepository.findByName(PasswordConstants.ENCRYPTION_KEY.getName());
        if(existingPassword.isEmpty()){
            throw new ResourceNotFoundException("Password", "password", "***********");
        }
        Password password = existingPassword.get();
        String encryptedPassword = password.getPassword();

        String newEncryptedPassword = encrypt(newPassword, PasswordConstants.ENCRYPTION_KEY.getName());
        password.setPassword(newEncryptedPassword);
        Password savedPassword = passwordRepository.save(password);

        resetToken.setUsed(true);
        tokenRepository.save(resetToken);


        logAudit(resetToken.getEmployee().getEmployeeId(), AuditActionType.PASSWORD_RESET, "Password successfully reset.", loginUser);
    }

    /**
     * Sends reset link email to user
     */
    private void sendPasswordResetEmail(String toEmail, String tokenValue, String loginUser) {
        log.info("Preparing password reset email for recipient={}, requestedBy={}", toEmail, loginUser);

        String resetLink = resetBaseUrl + "?token=" + tokenValue;
        log.debug("Generated reset link for email={} -> {}", toEmail, resetLink);

        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(fromEmail);
            message.setTo(toEmail);
            message.setSubject("Password Reset Request");
            message.setText("You requested a password reset.\n\n"
                    + "Click the link below to reset your password (valid for 15 minutes and single use):\n"
                    + resetLink + "\n\n"
                    + "If you did not request this, please ignore this email.");

            log.debug("Sending password reset email to {}", toEmail);
            mailSender.send(message);
            log.info("Password reset email successfully sent to {}", toEmail);

            // audit log for email sent
            logAudit(toEmail, AuditActionType.PASSWORD_RESET, "Password reset email sent.", loginUser);

        } catch (Exception ex) {
            log.error("Failed to send password reset email to {}. Error: {}", toEmail, ex.getMessage(), ex);
            throw ex;
        }
    }

    @Transactional(readOnly = true)
    public PasswordResetToken validateToken(String tokenValue, String loginUser) {
        PasswordResetToken token = tokenRepository.findByToken(tokenValue)
                .orElseThrow(() -> new IllegalArgumentException("Invalid token"));

        if (token.isUsed()) {
            throw new IllegalStateException("This link has already been used.");
        }

        if (token.getExpiryDate().isBefore(LocalDateTime.now())) {
            throw new IllegalStateException("This link has expired. Please request a new password reset.");
        }

        logAudit(token.getEmployee().getEmployeeId(), AuditActionType.PASSWORD_RESET, "Password reset token validated.", loginUser);

        return token;
    }

    /**
     * Generic audit logger
     */
    private void logAudit(String empId, AuditActionType action, String msg, String loginUser) {
        AuditLog auditLog = AuditLog.builder()
                .performedBy(loginUser) // store the loginUser as the actor
                .action(action)
                .message(msg)
                .timestamp(LocalDateTime.now())
                .createdOn(LocalDateTime.now())
                .build();
        auditLogRepository.save(auditLog);
    }



}

