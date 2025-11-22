package com.oit.skillportal.dto;

import javax.validation.constraints.*;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

@Data
public class AdditionalInfoDto {

    @NotNull(message = "Min year experience is required")
    private String minYearExperience;

    @NotNull(message = "Max year experience is required")
    private String maxYearExperience;

    @NotNull(message = "Total experience is required")
    private String totalExperience;

    @NotNull(message = "Relevant experience is required")
    private String revelantExperience;

    @NotNull(message = "Current salary is required")
    private String currentSalary;

    @NotNull(message = "Expected salary is required")
    private String expectedSalary;

    @NotNull(message = "Negotiated salary is required")
    private String negotiatedSalary;

    @NotBlank(message = "Notice period is required")
    private String noticePeriod;

    @JsonProperty("candidate_exception")
    private String candidateException;

    private String remark;

    @JsonProperty("client_name")
    private String clientName;
}

