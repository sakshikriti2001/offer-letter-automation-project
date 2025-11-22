package com.oit.skillportal.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;
import org.springframework.web.multipart.MultipartFile;

import javax.validation.constraints.NotEmpty;

@Data
public class TemplateDto {
    private long id;
    private String name;
    private String description;
    private String url;
    private String letter;
    @NotEmpty(message = "version is required")
    @JsonProperty(value = "file", access = JsonProperty.Access.WRITE_ONLY)
    private MultipartFile file;

}
