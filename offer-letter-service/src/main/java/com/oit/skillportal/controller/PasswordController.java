package com.oit.skillportal.controller;

import com.oit.skillportal.dto.PasswordDto;

import com.oit.skillportal.dto.PasswordUpdateDto;

import com.oit.skillportal.exception.ResourceNotFoundException;
import com.oit.skillportal.repository.EmployeeRepository;
import com.oit.skillportal.service.ForgottenPasswordService;
import com.oit.skillportal.service.PasswordService;
import com.oit.skillportal.utility.MessageResult;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;


@RestController
@AllArgsConstructor
@Slf4j
@RequestMapping(path = "/api/offer/password", produces = {MediaType.APPLICATION_JSON_VALUE})
public class  PasswordController {
    private PasswordService passwordService;
    @Autowired
    EmployeeRepository employeeRepository;
    @Autowired
    ForgottenPasswordService forgottenEmailService;


    @PostMapping("/save")
    public ResponseEntity<MessageResult> savePassword(@RequestBody PasswordDto passwordDto, HttpServletRequest request){
        /// Extract "LoginUser" from headers
        String loginUser = request.getHeader("LoginUser");
        if (loginUser == null || loginUser.isEmpty()) {
            return ResponseEntity.badRequest().body(MessageResult.error("Missing LoginUser header"));
        }
        passwordService.createPassword(passwordDto, loginUser);
        return ResponseEntity.status(HttpStatus.CREATED).body(MessageResult.success("Password successfully created", 201));
    }

    @PutMapping("/update")
    public ResponseEntity<MessageResult> updatePassword(@RequestBody PasswordDto passwordDto,  HttpServletRequest request){
        /// Extract "LoginUser" from headers
        String loginUser = request.getHeader("LoginUser");
        if (loginUser == null || loginUser.isEmpty()) {
            return ResponseEntity.badRequest().body(MessageResult.error("Missing LoginUser header"));
        }
        PasswordDto password = passwordService.updatePassword(passwordDto, loginUser);
        if(password == null){
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(MessageResult.error("Internal server error"));
        }
        return ResponseEntity.status(HttpStatus.OK).body(MessageResult.success("Password successfully updated", 200));
    }

    @PostMapping("/validate")
    public ResponseEntity<MessageResult> validatePassword(@RequestBody PasswordDto passwordDto, HttpServletRequest request) {
        /// Extract "LoginUser" from headers
        String loginUser = request.getHeader("LoginUser");
        if (loginUser == null || loginUser.isEmpty()) {
            return ResponseEntity.badRequest().body(MessageResult.error("Missing LoginUser header"));
        }
        try {
            boolean isValid = passwordService.validatePassword(passwordDto.getPassword(), loginUser);
            if (isValid) {
                return ResponseEntity.status(HttpStatus.OK)
                        .body(MessageResult.success("Password validated successfully", 200));
            } else {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(MessageResult.error(401, "Invalid password"));
            }
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(MessageResult.error("Internal server error"));
        }
    }


    // Forgot Password Endpoints


    @PostMapping("/forgot-password")
    public ResponseEntity<MessageResult> forgotPassword(@RequestParam String email, HttpServletRequest request) {
        String loginUser = request.getHeader("LoginUser");
        if (loginUser == null || loginUser.isEmpty()) {
            return ResponseEntity.badRequest().body(MessageResult.error("Missing LoginUser header"));
        }

        try {
            forgottenEmailService.initiateForgotPasswordByEmail(email, loginUser);
            return ResponseEntity.ok(MessageResult.success("If the email exists, a reset link has been sent."));
        } catch (ResourceNotFoundException ex) {
            // Hide existence of email
            return ResponseEntity.ok(MessageResult.success("If the email exists, a reset link has been sent."));
        } catch (Exception e) {
            return ResponseEntity.status(500).body(MessageResult.error("An unexpected error occurred."));
        }
    }




    @PostMapping("/reset-password")
    public ResponseEntity<MessageResult> resetPassword(@RequestBody PasswordUpdateDto dto, HttpServletRequest request) {
        /// Extract "LoginUser" from headers
        String loginUser = request.getHeader("LoginUser");
        if (loginUser == null || loginUser.isEmpty()) {
            return ResponseEntity.badRequest().body(MessageResult.error("Missing LoginUser header"));
        }
        try {
            log.info("Incoming reset request: token={}, newPassword={}, confirmPassword={}",
                    dto.getToken(), dto.getNewPassword(), dto.getConfirmPassword());

            // perform reset (this will validate token internally)
            forgottenEmailService.resetPassword(dto.getToken(), dto.getNewPassword(), dto.getConfirmPassword(), loginUser);

            return ResponseEntity.ok(MessageResult.success(
                    "Password updated successfully. Please log in with your new credentials."
            ));
        } catch (IllegalStateException | IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(MessageResult.error(e.getMessage()));
        } catch (Exception e) {
        log.error("Unexpected error during password reset", e);
        return ResponseEntity.status(500).body(MessageResult.error("An unexpected error occurred."));
    }

}

@GetMapping("/validate-token")
public ResponseEntity<MessageResult> validateToken(@RequestParam String token,  HttpServletRequest request) {
    /// Extract "LoginUser" from headers
    String loginUser = request.getHeader("LoginUser");
    if (loginUser == null || loginUser.isEmpty()) {
        return ResponseEntity.badRequest().body(MessageResult.error("Missing LoginUser header"));
    }
    try {
        forgottenEmailService.validateToken(token,loginUser);
        return ResponseEntity.ok(MessageResult.success("Token is valid"));
    } catch (Exception e) {
        return ResponseEntity.ok(MessageResult.error(e.getMessage()));
    }
}

}
