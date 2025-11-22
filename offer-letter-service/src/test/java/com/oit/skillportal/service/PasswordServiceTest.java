package com.oit.skillportal.service;

import com.oit.skillportal.constants.PasswordConstants;
import com.oit.skillportal.dto.PasswordDto;
import com.oit.skillportal.entity.Password;
import com.oit.skillportal.exception.ResourceAlreadyExistsException;
import com.oit.skillportal.exception.ResourceNotFoundException;
import com.oit.skillportal.repository.PasswordRepository;
import com.oit.skillportal.utility.JwtUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import org.modelmapper.ModelMapper;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@ExtendWith(MockitoExtension.class)
class PasswordServiceTest {

    @InjectMocks
    private PasswordService passwordService;

    @Mock
    private PasswordRepository passwordRepository;

    @Mock
    private ModelMapper modelMapper;

    private PasswordDto inputDto;
    private Password entity;
    private PasswordDto savedDto;

    @BeforeEach
    void setUp() {
        inputDto = new PasswordDto();
        inputDto.setPassword("1234");
        inputDto.setNewPassword("5678");

        entity = new Password();
        entity.setName("ENCRYPTION_KEY");
        entity.setPassword("encrypted_old_password");

        savedDto = new PasswordDto();
        savedDto.setPassword("encrypted_new_password");
    }

    // --- createPassword ---
    @Test
    @DisplayName("createPassword should throw exception when password already exists")
    void testCreatePassword_AlreadyExists() {
        when(passwordRepository.findByName(PasswordConstants.ENCRYPTION_KEY.getName())).thenReturn(Optional.of(entity));

        assertThrows(ResourceAlreadyExistsException.class, () ->
                passwordService.createPassword(inputDto,"testId"));
    }

    @Test
    @DisplayName("createPassword should create and return password when valid and not exists")
    void testCreatePassword_Success() {
        when(passwordRepository.findByName(PasswordConstants.ENCRYPTION_KEY.getName())).thenReturn(Optional.empty());
        when(modelMapper.map(inputDto, Password.class)).thenReturn(entity);
        when(passwordRepository.save(any(Password.class))).thenReturn(entity);
        when(modelMapper.map(entity, PasswordDto.class)).thenReturn(savedDto);

        PasswordDto result = passwordService.createPassword(inputDto,"testId");

        assertThat(result).isNotNull();
        assertThat(result.getPassword()).isEqualTo("encrypted_new_password");
    }

    // --- updatePassword ---
    @Test
    @DisplayName("updatePassword should return null if input is null")
    void testUpdatePassword_NullInput() {
        PasswordDto result = passwordService.updatePassword(null, "testId");
        assertThat(result).isNull();
    }

    @Test
    @DisplayName("updatePassword should return null if password is null")
    void testUpdatePassword_PasswordNull() {
        PasswordDto dto = new PasswordDto();
        dto.setPassword(null);
        PasswordDto result = passwordService.updatePassword(dto, "testId");
        assertThat(result).isNull();
    }

    @Test
    @DisplayName("updatePassword should throw ResourceNotFoundException when no password exists")
    void testUpdatePassword_NotFound() {
        when(passwordRepository.findByName(PasswordConstants.ENCRYPTION_KEY.getName())).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () ->
                passwordService.updatePassword(inputDto, "testId"));
    }

    @Test
    @DisplayName("updatePassword should throw RuntimeException when secret does not match")
    void testUpdatePassword_SecretMismatch() {
        PasswordDto dto = new PasswordDto();
        dto.setPassword("wrong");

        when(passwordRepository.findByName(PasswordConstants.ENCRYPTION_KEY.getName())).thenReturn(Optional.of(entity));

        try (MockedStatic<JwtUtil> mockedStatic = mockStatic(JwtUtil.class)) {
            mockedStatic.when(() -> JwtUtil.decrypt(anyString(), anyString())).thenReturn("original");

            RuntimeException ex = assertThrows(RuntimeException.class, () ->
                    passwordService.updatePassword(dto, "testId"));

            assertThat(ex.getMessage()).contains("Secret is not matching!");
        }
    }

    @Test
    @DisplayName("updatePassword should update and return new password when match is successful")
    void testUpdatePassword_Success() {
        inputDto.setPassword("1234");
        inputDto.setNewPassword("5678");

        when(passwordRepository.findByName(PasswordConstants.ENCRYPTION_KEY.getName())).thenReturn(Optional.of(entity));
        when(passwordRepository.save(any(Password.class))).thenReturn(entity);
        when(modelMapper.map(entity, PasswordDto.class)).thenReturn(savedDto);

        try (MockedStatic<JwtUtil> mockedStatic = mockStatic(JwtUtil.class)) {
            mockedStatic.when(() -> JwtUtil.decrypt(anyString(), anyString())).thenReturn("1234");
            mockedStatic.when(() -> JwtUtil.encrypt(eq("5678"), anyString())).thenReturn("encrypted_new_password");

            PasswordDto result = passwordService.updatePassword(inputDto, "testId");

            assertThat(result).isNotNull();
            assertThat(result.getPassword()).isEqualTo("encrypted_new_password");
        }
    }



    @Test
    @DisplayName("getLatestPassword should return mapped PasswordDto when found")
    void testGetLatestPassword_Found() {
        when(passwordRepository.findFirstByOrderByCreatedAtDesc()).thenReturn(Optional.of(entity));
        when(modelMapper.map(entity, PasswordDto.class)).thenReturn(savedDto);

        PasswordDto result = passwordService.getLatestPassword();

        assertThat(result).isNotNull();
        assertThat(result.getPassword()).isEqualTo("encrypted_new_password");
    }

    @Test
    @DisplayName("getLatestPassword should return null when no password exists")
    void testGetLatestPassword_NotFound() {
        when(passwordRepository.findFirstByOrderByCreatedAtDesc()).thenReturn(Optional.empty());

        PasswordDto result = passwordService.getLatestPassword();

        assertThat(result).isNull();
    }

    @Test
    @DisplayName("getPasswordByName should return null (not implemented)")
    void testGetPasswordByName_ReturnsNull() {
        assertThat(passwordService.getPasswordByName()).isNull();
    }

    @Test
    @DisplayName("validatePassword should return false if no password exists")
    void testValidatePassword_NoPasswordExists() {
        when(passwordRepository.findByName(PasswordConstants.ENCRYPTION_KEY.getName())).thenReturn(Optional.empty());

        boolean result = passwordService.validatePassword("1234", "testId");

        assertThat(result).isFalse();
    }
    @Test
    @DisplayName("validatePassword should return true when decrypted password matches")
    void testValidatePassword_PasswordMatches() {
        // Arrange
        Password passwordEntity = new Password();
        passwordEntity.setPassword("encrypted_old_password");

        when(passwordRepository.findByName(PasswordConstants.ENCRYPTION_KEY.getName()))
                .thenReturn(Optional.of(passwordEntity));

        try (MockedStatic<JwtUtil> mockedStatic = mockStatic(JwtUtil.class)) {
            // Ensure correct mocking for the static method
            mockedStatic.when(() -> JwtUtil.decrypt(anyString(), anyString()))
                    .thenReturn("1234");


            // Act
            boolean result = passwordService.validatePassword("1234", "testId");

            // Assert
            assertThat(result).isTrue();
        }
    }


    @Test
    @DisplayName("validatePassword should return false when decrypted password does not match input")
    void testValidatePassword_PasswordDoesNotMatch() {
        // Arrange
        Password passwordEntity = new Password();
        passwordEntity.setPassword("encrypted_old_password");

        when(passwordRepository.findByName(PasswordConstants.ENCRYPTION_KEY.getName()))
                .thenReturn(Optional.of(passwordEntity));

        // Use correct static mock
        try (MockedStatic<JwtUtil> mockedStatic = mockStatic(JwtUtil.class)) {
            mockedStatic.when(() ->
                            JwtUtil.decrypt("encrypted_old_password", PasswordConstants.ENCRYPTION_KEY.getName()))
                    .thenReturn("wrong_password"); // <-- ensure this is NOT null

            // Act
            boolean result = passwordService.validatePassword("1234", "testId");

            // Assert
            assertThat(result).isFalse();
        }
    }




}
