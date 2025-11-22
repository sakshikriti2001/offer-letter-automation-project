package com.oit.skillportal.service;

import com.oit.skillportal.constants.PasswordConstants;
import com.oit.skillportal.dto.PasswordDto;
import com.oit.skillportal.entity.Employee;
import com.oit.skillportal.entity.Password;
import com.oit.skillportal.entity.PasswordResetToken;
import com.oit.skillportal.exception.ResourceAlreadyExistsException;
import com.oit.skillportal.exception.ResourceNotFoundException;
import com.oit.skillportal.repository.AuditLogRepository;
import com.oit.skillportal.repository.PasswordRepository;
import com.oit.skillportal.repository.PasswordResetTokenRepository;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

import static com.oit.skillportal.utility.JwtUtil.decrypt;
import static com.oit.skillportal.utility.JwtUtil.encrypt;

@AllArgsConstructor
@Service
@Slf4j
public class PasswordService {
    private PasswordRepository passwordRepository;
    private ModelMapper modelMapper;
    private final PasswordResetTokenRepository tokenRepository;
    private final JavaMailSender mailSender;
    private final AuditLogRepository auditLogRepository;

    public PasswordDto createPassword(PasswordDto passwordDto, String loginUser) {
        log.info("PasswordServiceImpl : createPassword()");
        if(passwordDto == null){
            log.error("Password is null");
        }

        Optional<Password> isExists = passwordRepository.findByName(PasswordConstants.ENCRYPTION_KEY.getName());
        if(isExists.isPresent()){
            log.error("Password already exists!.");
            throw new ResourceAlreadyExistsException("Password already exists!.");
        }

        Password password = modelMapper.map(passwordDto, Password.class);
        password.setName(PasswordConstants.ENCRYPTION_KEY.getName());
        String encryptedPass = encrypt(password.getPassword(), PasswordConstants.ENCRYPTION_KEY.getName());
        password.setPassword(encryptedPass);
        Password savedPassword = passwordRepository.save(password);
        return modelMapper.map(savedPassword, PasswordDto.class);
    }

    public PasswordDto updatePassword(PasswordDto passwordDto, String loginUser) {
        log.info("PasswordServiceImpl : createPassword()");
        if(passwordDto == null || passwordDto.getPassword() == null){
            log.error("Password is null");
            return null;
        }
        Optional<Password> existingPassword = passwordRepository.findByName(PasswordConstants.ENCRYPTION_KEY.getName());
        if(existingPassword.isEmpty()){
            throw new ResourceNotFoundException("Password", "password", "***********");
        }
        Password password = existingPassword.get();
        String encryptedPassword = password.getPassword();
        String decryptedPassword = decrypt(encryptedPassword, PasswordConstants.ENCRYPTION_KEY.getName());
        if(!passwordDto.getPassword().equals(decryptedPassword)){
            throw new RuntimeException("Secret is not matching!");
        }

        String newEncryptedPassword = encrypt(passwordDto.getNewPassword(), PasswordConstants.ENCRYPTION_KEY.getName());
        password.setPassword(newEncryptedPassword);
        Password savedPassword = passwordRepository.save(password);
        return modelMapper.map(savedPassword, PasswordDto.class);
    }

    public PasswordDto getLatestPassword() {
        Password password = passwordRepository.findFirstByOrderByCreatedAtDesc().orElse(null);
        return modelMapper.map(password, PasswordDto.class);
    }

    public PasswordDto getPasswordByName() {
        return null;
    }


    // Validate Password
    public boolean validatePassword(String providedPassword, String loginUser) {
        Optional<Password> existingPasswordOpt = passwordRepository.findByName(PasswordConstants.ENCRYPTION_KEY.getName());
        if (existingPasswordOpt.isEmpty()) {
            log.error("No password found for validation.");
            return false;
        }

        Password existingPassword = existingPasswordOpt.get();
        String encryptedPassword = existingPassword.getPassword();
        String decryptedPassword = decrypt(encryptedPassword, PasswordConstants.ENCRYPTION_KEY.getName());

        return decryptedPassword.equals(providedPassword);
    }

    //forgotten services
    @Transactional
    public PasswordResetToken createToken(Employee employee) {
        // invalidate previous tokens
        tokenRepository.invalidateTokensByEmployeeId(employee.getEmployeeId());

        // create new one
        PasswordResetToken token = PasswordResetToken.builder()
                .token(UUID.randomUUID().toString())
                .employee(employee)
                .expiryDate(LocalDateTime.now().plusMinutes(15)) // override default if needed
                .used(false)
                .build();

        return tokenRepository.save(token);
    }

    @Transactional(readOnly = true)
    public PasswordResetToken validateToken(String tokenValue) {
        PasswordResetToken token = tokenRepository.findByToken(tokenValue)
                .orElseThrow(() -> new IllegalArgumentException("Invalid token"));

        if (token.isUsed()) {
            throw new IllegalStateException("Token already used");
        }
        if (token.getExpiryDate().isBefore(LocalDateTime.now())) {
            throw new IllegalStateException("Token expired");
        }
        return token;
    }

    @Transactional
    public void markTokenAsUsed(String tokenValue) {
        PasswordResetToken token = validateToken(tokenValue);
        token.setUsed(true);
        tokenRepository.save(token);
    }

}
