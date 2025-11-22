package com.oit.skillportal.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.oit.skillportal.config.TestSecurityConfig;
import com.oit.skillportal.dto.PasswordDto;
import com.oit.skillportal.dto.PasswordUpdateDto;
import com.oit.skillportal.entity.Employee;
import com.oit.skillportal.entity.PasswordResetToken;
import com.oit.skillportal.exception.ResourceNotFoundException;
import com.oit.skillportal.repository.EmployeeRepository;
import com.oit.skillportal.repository.PasswordResetTokenRepository;
import com.oit.skillportal.service.ForgottenPasswordService;
import com.oit.skillportal.service.PasswordService;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.junit.jupiter.SpringExtension;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.LocalDateTime;

import static org.assertj.core.api.AssertionsForClassTypes.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@Import(TestSecurityConfig.class)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@ExtendWith(MockitoExtension.class)
class PasswordControllerTest {

    @InjectMocks
    private PasswordController passwordController;

    @Mock
    private PasswordService passwordService;

    @Mock
    private EmployeeRepository employeeRepository;

    @Mock
    private ForgottenPasswordService forgottenEmailService;

    private MockMvc mockMvc;
    private ObjectMapper objectMapper;

    private PasswordDto passwordDto;
    private PasswordUpdateDto passwordUpdateDto;

    @BeforeAll
    void setUpData() {
        objectMapper = new ObjectMapper();
        passwordDto = new PasswordDto();
        passwordDto.setId(1L);
        passwordDto.setPassword("TestPass123!");

        passwordUpdateDto = new PasswordUpdateDto();
        passwordUpdateDto.setToken("reset-token");
        passwordUpdateDto.setNewPassword("NewPass123!");
        passwordUpdateDto.setConfirmPassword("NewPass123!");
    }

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(passwordController).build();
    }

    // --- savePassword ---
    // --- updatePassword ---
    @Test
    @DisplayName("PUT /api/offer/password/update should return 200 OK with success message when update succeeds")
    void testUpdatePassword_ReturnsOk() throws Exception {
        PasswordDto passwordDto = new PasswordDto();
        passwordDto.setId(1L);
        passwordDto.setPassword("testPassword123");

        // Mock service to return a valid DTO
        when(passwordService.updatePassword(any(PasswordDto.class), eq("E26040"))).thenReturn(passwordDto);

        var result = mockMvc.perform(put("/api/offer/password/update")
                        .header("LoginUser", "E26040") // Required header
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(passwordDto)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SUCCESS"))
                .andExpect(jsonPath("$.message").value("Password successfully updated"))
                .andReturn();

        assertThat(result.getResponse().getContentAsString()).contains("Password successfully updated");
    }

    @Test
    @DisplayName("PUT /api/offer/password/update should return 400 BAD_REQUEST when LoginUser header is missing")
    void testUpdatePassword_MissingLoginUserHeader() throws Exception {
        PasswordDto passwordDto = new PasswordDto();
        passwordDto.setId(1L);
        passwordDto.setPassword("testPassword123");

        var result = mockMvc.perform(put("/api/offer/password/update")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(passwordDto)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value("FAIL"))
                .andExpect(jsonPath("$.message").value("Missing LoginUser header"))
                .andReturn();

        assertThat(result.getResponse().getContentAsString()).contains("Missing LoginUser header");
    }

    @Test
    @DisplayName("PUT /api/offer/password/update should return 500 INTERNAL_SERVER_ERROR when service returns null")
    void testUpdatePassword_ReturnsError() throws Exception {
        PasswordDto passwordDto = new PasswordDto();
        passwordDto.setId(1L);
        passwordDto.setPassword("testPassword123");

        when(passwordService.updatePassword(any(PasswordDto.class), eq("E26040"))).thenReturn(null);

        var result = mockMvc.perform(put("/api/offer/password/update")
                        .header("LoginUser", "E26040")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(passwordDto)))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.status").value("FAIL"))
                .andExpect(jsonPath("$.message").value("Internal server error"))
                .andReturn();

        assertThat(result.getResponse().getContentAsString()).contains("Internal server error");
    }


    // --- validatePassword ---
    @Test
    @DisplayName("POST /api/offer/password/validate should return 200 OK for valid password")
    void testValidatePassword_Success() throws Exception {
        PasswordDto dto = new PasswordDto();
        dto.setPassword("validPassword");

        when(passwordService.validatePassword(eq("validPassword"), eq("E26040"))).thenReturn(true);

        var result = mockMvc.perform(post("/api/offer/password/validate")
                        .header("LoginUser", "E26040")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SUCCESS"))
                .andExpect(jsonPath("$.message").value("Password validated successfully"))
                .andReturn();

        assertThat(result.getResponse().getContentAsString()).contains("validated successfully");
    }

    @Test
    @DisplayName("POST /api/offer/password/validate should return 401 for invalid password")
    void testValidatePassword_Invalid() throws Exception {
        PasswordDto dto = new PasswordDto();
        dto.setPassword("invalidPassword");

        when(passwordService.validatePassword(eq("invalidPassword"), eq("E26040"))).thenReturn(false);

        var result = mockMvc.perform(post("/api/offer/password/validate")
                        .header("LoginUser", "E26040")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value("FAIL"))
                .andExpect(jsonPath("$.message").value("Invalid password"))
                .andReturn();

        assertThat(result.getResponse().getContentAsString()).contains("Invalid password");
    }

    @Test
    @DisplayName("POST /api/offer/password/validate should return 400 Bad Request when LoginUser header is missing")
    void testValidatePassword_MissingHeader() throws Exception {
        PasswordDto dto = new PasswordDto();
        dto.setPassword("anyPassword");

        var result = mockMvc.perform(post("/api/offer/password/validate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value("FAIL"))
                .andExpect(jsonPath("$.message").value("Missing LoginUser header"))
                .andReturn();

        assertThat(result.getResponse().getContentAsString()).contains("Missing LoginUser header");
    }

    @Test
    @DisplayName("POST /api/offer/password/validate should return 500 INTERNAL_SERVER_ERROR on service exception")
    void testValidatePassword_Exception() throws Exception {
        PasswordDto dto = new PasswordDto();
        dto.setPassword("anyPassword");

        when(passwordService.validatePassword(eq("anyPassword"), eq("E26040")))
                .thenThrow(new RuntimeException("unexpected"));

        var result = mockMvc.perform(post("/api/offer/password/validate")
                        .header("LoginUser", "E26040")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.status").value("FAIL"))
                .andExpect(jsonPath("$.message").value("Internal server error"))
                .andReturn();

        assertThat(result.getResponse().getContentAsString()).contains("Internal server error");
    }

// --- forgotPassword ---

    @Test
    @DisplayName("POST /api/offer/password/forgot-password returns generic success if service succeeds")
    void testForgotPassword_Success() throws Exception {
        Mockito.doNothing()
                .when(forgottenEmailService)
                .initiateForgotPasswordByEmail("emp123.com", "testUser");

        var result = mockMvc.perform(post("/api/offer/password/forgot-password")
                        .param("email", "emp123.com")   // ✅ match stubbed input
                        .header("LoginUser", "testUser"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SUCCESS"))
                .andExpect(jsonPath("$.message").value("If the email exists, a reset link has been sent.")) // ✅ match controller
                .andReturn();

        assertThat(result.getResponse().getContentAsString()).contains("reset link has been sent");
    }

    @Test
    @DisplayName("POST /api/offer/password/forgot-password returns generic success if ResourceNotFoundException thrown")
    void testForgotPassword_ResourceNotFound() throws Exception {
        doThrow(new ResourceNotFoundException("Not found"))
                .when(forgottenEmailService)
                .initiateForgotPasswordByEmail("emp404.com", "testUser");

        var result = mockMvc.perform(post("/api/offer/password/forgot-password")
                        .param("email", "emp404.com")   // ✅ match stubbed input
                        .header("LoginUser", "testUser"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SUCCESS"))
                .andExpect(jsonPath("$.message").value("If the email exists, a reset link has been sent.")) // ✅ match controller
                .andReturn();

        assertThat(result.getResponse().getContentAsString()).contains("reset link has been sent");
    }


    @Test
    @DisplayName("POST /api/offer/password/forgot-password returns 500 on unexpected exception")
    void testForgotPassword_UnexpectedException() throws Exception {
        doThrow(new RuntimeException("DB down"))
                .when(forgottenEmailService).initiateForgotPasswordByEmail("empErr.com", "testUser");

        var result = mockMvc.perform(post("/api/offer/password/forgot-password")
                        .param("email", "empErr.com")  // ✅ correct param name
                        .header("LoginUser", "testUser"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.status").value("FAIL"))
                .andExpect(jsonPath("$.message").value("An unexpected error occurred."))
                .andReturn();

        assertThat(result.getResponse().getContentAsString()).contains("unexpected error");
    }


    // --- resetPassword ---
    @Test
    @DisplayName("POST /api/offer/password/reset-password returns success if service call succeeds")
    void testResetPassword_Success() throws Exception {
        // Arrange: do nothing when service is called with 4 params
        Mockito.doNothing().when(forgottenEmailService)
                .resetPassword(anyString(), anyString(), anyString(), anyString());

        // Act
        var result = mockMvc.perform(post("/api/offer/password/reset-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("LoginUser", "testUser") // pass loginUser header
                        .content(objectMapper.writeValueAsString(passwordUpdateDto)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SUCCESS"))
                .andExpect(jsonPath("$.message").value("Password updated successfully. Please log in with your new credentials."))
                .andReturn();

        // Assert
        assertThat(result.getResponse().getContentAsString()).contains("Password updated successfully");

        // Verify service call includes loginUser
        verify(forgottenEmailService).resetPassword(
                eq(passwordUpdateDto.getToken()),
                eq(passwordUpdateDto.getNewPassword()),
                eq(passwordUpdateDto.getConfirmPassword()),
                eq("testUser")
        );
    }

    @Test
    @DisplayName("POST /api/offer/password/reset-password returns 400 if IllegalStateException thrown")
    void testResetPassword_IllegalState() throws Exception {
        doThrow(new IllegalStateException("Token expired")).when(forgottenEmailService)
                .resetPassword(anyString(), anyString(), anyString(), anyString());

        var result = mockMvc.perform(post("/api/offer/password/reset-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("LoginUser", "testUser")
                        .content(objectMapper.writeValueAsString(passwordUpdateDto)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value("FAIL"))
                .andExpect(jsonPath("$.message").value("Token expired"))
                .andReturn();

        assertThat(result.getResponse().getContentAsString()).contains("Token expired");
    }

    @Test
    @DisplayName("POST /api/offer/password/reset-password returns 400 if IllegalArgumentException thrown")
    void testResetPassword_IllegalArgument() throws Exception {
        doThrow(new IllegalArgumentException("Passwords do not match")).when(forgottenEmailService)
                .resetPassword(anyString(), anyString(), anyString(), anyString());

        var result = mockMvc.perform(post("/api/offer/password/reset-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("LoginUser", "testUser")
                        .content(objectMapper.writeValueAsString(passwordUpdateDto)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value("FAIL"))
                .andExpect(jsonPath("$.message").value("Passwords do not match"))
                .andReturn();

        assertThat(result.getResponse().getContentAsString()).contains("Passwords do not match");
    }

    @Test
    @DisplayName("POST /api/offer/password/reset-password returns 500 on unexpected exception")
    void testResetPassword_UnexpectedException() throws Exception {
        doThrow(new RuntimeException("DB error")).when(forgottenEmailService)
                .resetPassword(anyString(), anyString(), anyString(), anyString());

        var result = mockMvc.perform(post("/api/offer/password/reset-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("LoginUser", "testUser")
                        .content(objectMapper.writeValueAsString(passwordUpdateDto)))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.status").value("FAIL"))
                .andExpect(jsonPath("$.message").value("An unexpected error occurred."))
                .andReturn();

        assertThat(result.getResponse().getContentAsString()).contains("unexpected error");
    }


    // --- validateToken ---
    @Test
    @DisplayName("GET /api/offer/password/validate-token returns success if service call succeeds")
    void testValidateToken_Success() throws Exception {
        // Create a dummy token to return
        PasswordResetToken dummyToken = new PasswordResetToken();
        dummyToken.setToken("tok123");
        dummyToken.setUsed(false);
        dummyToken.setExpiryDate(LocalDateTime.now().plusMinutes(15));
        dummyToken.setEmployee(new Employee()); // set a dummy employee if needed

        // Mock service call with loginUser
        when(forgottenEmailService.validateToken("tok123", "testUser")).thenReturn(dummyToken);

        var result = mockMvc.perform(get("/api/offer/password/validate-token")
                        .param("token", "tok123")
                        .header("LoginUser", "testUser")) // pass loginUser
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SUCCESS"))
                .andExpect(jsonPath("$.message").value("Token is valid"))
                .andReturn();

        assertThat(result.getResponse().getContentAsString()).contains("Token is valid");

        // Verify that service was called with token + loginUser
        verify(forgottenEmailService).validateToken("tok123", "testUser");
    }

    @Test
    @DisplayName("GET /api/offer/password/validate-token returns error if exception thrown")
    void testValidateToken_Error() throws Exception {
        doThrow(new IllegalArgumentException("Invalid token"))
                .when(forgottenEmailService).validateToken("tokBad", "testUser");

        var result = mockMvc.perform(get("/api/offer/password/validate-token")
                        .param("token", "tokBad")
                        .header("LoginUser", "testUser")) // pass loginUser
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("FAIL"))
                .andExpect(jsonPath("$.message").value("Invalid token"))
                .andReturn();

        assertThat(result.getResponse().getContentAsString()).contains("Invalid token");

        verify(forgottenEmailService).validateToken("tokBad", "testUser");
    }

}
