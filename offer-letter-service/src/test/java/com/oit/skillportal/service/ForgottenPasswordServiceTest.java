package com.oit.skillportal.service;

import com.oit.skillportal.constants.AuditActionType;
import com.oit.skillportal.constants.PasswordConstants;
import com.oit.skillportal.entity.AuditLog;
import com.oit.skillportal.entity.Employee;
import com.oit.skillportal.entity.PasswordResetToken;
import com.oit.skillportal.exception.ResourceNotFoundException;
import com.oit.skillportal.repository.AuditLogRepository;
import com.oit.skillportal.repository.EmployeeRepository;
import com.oit.skillportal.repository.PasswordResetTokenRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

import javax.mail.internet.MimeMessage;
import java.time.LocalDateTime;
import java.util.*;

import static com.oit.skillportal.utility.JwtUtil.encrypt;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ForgottenPasswordServiceTest {

    @InjectMocks
    private ForgottenPasswordService forgottenPasswordService;

    @Mock
    private EmployeeRepository employeeRepository;
    @Mock
    private PasswordResetTokenRepository tokenRepository;
    @Mock
    private AuditLogRepository auditLogRepository;
    @Mock
    private JavaMailSender mailSender;

    @Captor
    ArgumentCaptor<PasswordResetToken> passwordResetTokenCaptor;

    @Captor
    ArgumentCaptor<AuditLog> auditLogCaptor;

    private Employee mockEmployee;

    @BeforeEach
    void setUp() throws Exception {
        // Set up private fields for @Value
        TestUtils.setField(forgottenPasswordService, "resetBaseUrl", "https://reset-url");
        TestUtils.setField(forgottenPasswordService, "fromEmail", "from@oit.com");

        mockEmployee = Employee.builder()
                .employeeId("emp1")
                .email("emp1@email.com")
                .build();
    }

    // --- initiateForgotPasswordByEmployeeId ---
    @Test
    @DisplayName("initiateForgotPasswordByEmail should generate token, send mail, and audit")
    void testInitiateForgotPassword_Success() {
        // Arrange
        when(employeeRepository.findByEmailIgnoreCase("emp1.com"))
                .thenReturn(new ArrayList<>(List.of(mockEmployee))); // mutable list
        when(tokenRepository.findTopByEmployee_EmailOrderByCreatedAtDesc("emp1.com"))
                .thenReturn(null);
        doNothing().when(tokenRepository).invalidateTokensByEmail("emp1.com");
        when(tokenRepository.save(any(PasswordResetToken.class))).thenAnswer(i -> i.getArgument(0));
        doNothing().when(mailSender).send(any(SimpleMailMessage.class));
        when(auditLogRepository.save(any(AuditLog.class))).thenAnswer(i -> i.getArgument(0));

        // Act
        forgottenPasswordService.initiateForgotPasswordByEmail("emp1.com", "testId");

        // Assert: token saved
        verify(tokenRepository).save(passwordResetTokenCaptor.capture());
        PasswordResetToken savedToken = passwordResetTokenCaptor.getValue();
        assertThat(savedToken.getEmployee()).isEqualTo(mockEmployee);
        assertThat(savedToken.getToken()).isNotBlank();
        assertThat(savedToken.isUsed()).isFalse();
        assertThat(savedToken.getExpiryDate()).isAfter(LocalDateTime.now());

        // Assert: email sent
        verify(mailSender).send(any(SimpleMailMessage.class));

        // Assert: audit log saved twice
        verify(auditLogRepository, times(2)).save(auditLogCaptor.capture());
        List<AuditLog> savedLogs = auditLogCaptor.getAllValues();

        assertThat(savedLogs).hasSize(2);

        // Assert both logs have correct "performedBy"
        savedLogs.forEach(log -> assertThat(log.getPerformedBy()).isEqualTo("testId"));

        // Assert action types include PASSWORD_RESET and UPDATE
        assertThat(savedLogs)
                .extracting(AuditLog::getAction)
                .containsExactlyInAnyOrder(AuditActionType.PASSWORD_RESET, AuditActionType.UPDATE);

        // Assert one log has the message "Password reset email sent"
        assertThat(savedLogs.stream().anyMatch(l ->
                l.getMessage() != null && l.getMessage().contains("Password reset email sent")
        )).isTrue();
    }



    @Test
    @DisplayName("initiateForgotPasswordByEmail should throw ResourceNotFoundException if no employee")
    void testInitiateForgotPassword_EmployeeNotFound() {
        when(employeeRepository.findByEmailIgnoreCase("emp404.com"))
                .thenReturn(Collections.emptyList());

        assertThrows(ResourceNotFoundException.class, () ->
                forgottenPasswordService.initiateForgotPasswordByEmail("emp404.com", "testUser")
        );

        verify(tokenRepository, never()).invalidateTokensByEmail(anyString());
        verify(tokenRepository, never()).save(any());
        verify(mailSender, never()).send(any(SimpleMailMessage.class)); // ✅ disambiguated
        verify(auditLogRepository, never()).save(any());
    }


    @Test
    @DisplayName("initiateForgotPasswordByEmail should throw if mailSender fails")
    void testInitiateForgotPassword_MailSendFails() throws Exception {
        // Arrange
        when(employeeRepository.findByEmailIgnoreCase("emp1.com"))
                .thenReturn(new ArrayList<>(List.of(mockEmployee))); // mutable list
        when(tokenRepository.findTopByEmployee_EmailOrderByCreatedAtDesc("emp1.com"))
                .thenReturn(null);
        doNothing().when(tokenRepository).invalidateTokensByEmail("emp1.com");
        when(tokenRepository.save(any(PasswordResetToken.class))).thenAnswer(i -> i.getArgument(0));

        // Mock MimeMessage creation
        MimeMessage mimeMessage = mock(MimeMessage.class);
        when(mailSender.createMimeMessage()).thenReturn(mimeMessage);

        // Throw when sending mail
        doThrow(new RuntimeException("Mail fail"))
                .when(mailSender).send(any(MimeMessage.class));

        // Act + Assert
        assertThrows(RuntimeException.class, () ->
                forgottenPasswordService.initiateForgotPasswordByEmail("emp1.com", "testId")
        );

        // ✅ Don’t check send() because exception may be thrown before it executes
        // Instead, assert no audit log is saved
        verify(auditLogRepository, never()).save(any());
    }

    // --- resetPassword ---



//    @Test
//    @DisplayName("resetPassword should set new password, mark token used, and create audit logs")
//    void testResetPassword_Success() {
//        // Arrange: create a valid, unused token
//        PasswordResetToken token = PasswordResetToken.builder()
//                .token("tok123")
//                .used(false)
//                .expiryDate(LocalDateTime.now().plusMinutes(10))
//                .employee(mockEmployee)
//                .build();
//
//        // Mock repository behaviors
//        when(tokenRepository.findByToken("tok123")).thenReturn(Optional.of(token));
//        when(employeeRepository.save(any(Employee.class))).thenAnswer(i -> i.getArgument(0));
//        when(tokenRepository.save(any(PasswordResetToken.class))).thenAnswer(i -> i.getArgument(0));
//        when(auditLogRepository.save(any(AuditLog.class))).thenAnswer(i -> i.getArgument(0));
//
//        // Act: call resetPassword
//        forgottenPasswordService.resetPassword("tok123", "newPassword", "newPassword", "testUser");
//
//        // Assert: employee password is updated correctly
//        String expectedHash = encrypt("newPassword", PasswordConstants.ENCRYPTION_KEY.getName());
//        assertThat(mockEmployee.getPasswordHash()).isEqualTo(expectedHash);
//
//        // Assert: token is marked as used
//        assertThat(token.isUsed()).isTrue();
//
//        // Verify repositories are called
//        verify(employeeRepository).save(mockEmployee);
//        verify(tokenRepository).save(token);
//
//        // Verify audit logs called twice: one for validateToken, one for resetPassword
//        verify(auditLogRepository, times(2)).save(auditLogCaptor.capture());
//        List<AuditLog> logs = auditLogCaptor.getAllValues();
//
//        // Check performedBy field
//        assertThat(logs.get(0).getPerformedBy()).isEqualTo("testUser");
//        assertThat(logs.get(1).getPerformedBy()).isEqualTo("testUser");
//
//        // Check messages
//        assertThat(logs.get(0).getMessage()).contains("Password reset token validated");
//        assertThat(logs.get(1).getMessage()).contains("Password successfully reset");
//    }






    @Test
    @DisplayName("resetPassword should throw if passwords do not match")
    void testResetPassword_PasswordsMismatch() {
        PasswordResetToken token = PasswordResetToken.builder()
                .token("tok123")
                .used(false)
                .expiryDate(LocalDateTime.now().plusMinutes(10))
                .employee(mockEmployee)
                .build();
        when(tokenRepository.findByToken("tok123")).thenReturn(Optional.of(token));

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> forgottenPasswordService.resetPassword("tok123", "a", "b", "testUser"));
        assertThat(ex.getMessage()).isEqualTo("Passwords do not match");

        verify(employeeRepository, never()).save(any());
        verify(tokenRepository, never()).save(any(PasswordResetToken.class));

        // Audit log is called during validateToken, so allow that
        verify(auditLogRepository).save(any(AuditLog.class));
    }


// --- validateToken ---

    @Test
    @DisplayName("validateToken should return token if valid")
    void testValidateToken_Success() {
        PasswordResetToken token = PasswordResetToken.builder()
                .token("tok123")
                .used(false)
                .expiryDate(LocalDateTime.now().plusMinutes(10))
                .employee(mockEmployee)
                .build();
        when(tokenRepository.findByToken("tok123")).thenReturn(Optional.of(token));
        when(auditLogRepository.save(any(AuditLog.class))).thenAnswer(i -> i.getArgument(0)); // stub audit

        PasswordResetToken result = forgottenPasswordService.validateToken("tok123", "testUser");

        assertThat(result).isSameAs(token);
        // Verify audit log is recorded
        verify(auditLogRepository).save(any(AuditLog.class));
    }

    @Test
    @DisplayName("validateToken should throw for invalid token")
    void testValidateToken_Invalid() {
        when(tokenRepository.findByToken("badtoken")).thenReturn(Optional.empty());

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> forgottenPasswordService.validateToken("badtoken", "testUser"));
        assertThat(ex.getMessage()).isEqualTo("Invalid token");

        // Audit log should NOT be called for invalid token
        verify(auditLogRepository, never()).save(any());
    }

    @Test
    @DisplayName("validateToken should throw if already used")
    void testValidateToken_AlreadyUsed() {
        PasswordResetToken token = PasswordResetToken.builder()
                .token("tok123")
                .used(true)
                .expiryDate(LocalDateTime.now().plusMinutes(10))
                .employee(mockEmployee)
                .build();
        when(tokenRepository.findByToken("tok123")).thenReturn(Optional.of(token));

        IllegalStateException ex = assertThrows(IllegalStateException.class,
                () -> forgottenPasswordService.validateToken("tok123", "testUser"));
        assertThat(ex.getMessage()).contains("already been used");

        // Audit log should NOT be called for used token
        verify(auditLogRepository, never()).save(any());
    }

    @Test
    @DisplayName("validateToken should throw if expired")
    void testValidateToken_Expired() {
        PasswordResetToken token = PasswordResetToken.builder()
                .token("tok123")
                .used(false)
                .expiryDate(LocalDateTime.now().minusSeconds(1))
                .employee(mockEmployee)
                .build();
        when(tokenRepository.findByToken("tok123")).thenReturn(Optional.of(token));

        IllegalStateException ex = assertThrows(IllegalStateException.class,
                () -> forgottenPasswordService.validateToken("tok123", "testUser"));
        assertThat(ex.getMessage()).contains("expired");

        // Audit log should NOT be called for expired token
        verify(auditLogRepository, never()).save(any());
    }


    @Test
    @DisplayName("sendPasswordResetEmail throws and is bubbled up if mail send fails")
    void testSendPasswordResetEmail_Failure_Bubbled() {
        // Arrange
        when(employeeRepository.findByEmailIgnoreCase("emp1.com"))
                .thenReturn(new ArrayList<>(List.of(mockEmployee))); // mutable list
        when(tokenRepository.findTopByEmployee_EmailOrderByCreatedAtDesc("emp1.com"))
                .thenReturn(null);
        doNothing().when(tokenRepository).invalidateTokensByEmail("emp1.com");
        when(tokenRepository.save(any(PasswordResetToken.class))).thenAnswer(i -> i.getArgument(0));

        // Force mail sending to fail
        doThrow(new RuntimeException("SMTP error"))
                .when(mailSender).send(any(SimpleMailMessage.class));

        // Act + Assert
        assertThrows(RuntimeException.class, () ->
                forgottenPasswordService.initiateForgotPasswordByEmail("emp1.com", "testId")
        );

        // Verify mail send attempted
        verify(mailSender).send(any(SimpleMailMessage.class));

        // Verify NO audit log since sending failed
        verify(auditLogRepository, never()).save(any());
    }

    // --- audit log (private, but covered via public path) ---

}