package com.oit.skillportal.dto;

import lombok.Data;

@Data
public class PasswordDto {
    private long id;
    private String name;
    private String password;
    private String newPassword;
}
