package com.oit.skillportal.dto;


import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

import javax.validation.constraints.NotBlank;

@Data
public class PasswordUpdateDto {
    @NotBlank
    private String token;


    @JsonProperty("newPassword")
    private String newPassword;


    @NotBlank
    @JsonProperty("confirmPassword")
    private String confirmPassword;
}