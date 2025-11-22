package com.oit.skillportal.constants;

import lombok.Getter;

@Getter
public enum PasswordConstants {
    ENCRYPTION_KEY("encryption-key-for-user-password-12345");

    private final String name;
    PasswordConstants(String name){
        this.name = name;
    }
}
