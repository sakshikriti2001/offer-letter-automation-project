package com.oit.skillportal.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.google.gson.annotations.SerializedName;
import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

import javax.validation.constraints.Min;
import javax.validation.constraints.NotEmpty;
import javax.validation.constraints.NotNull;
import java.time.LocalDate;

@Data
public class SalaryInfoDto {

    @NotEmpty(message = "CTC is required")
    private String ctc;

    @NotEmpty(message = "PLI is required")
    private String pli;

    @NotEmpty(message = "Location is required")
    private String location;

    @NotNull(message = "Children is required")
    @Min(value = 0, message = "Children must be numeric")
    private Integer children;

    @NotEmpty(message = "PF is required")
    private String pf;




    @NotEmpty(message = "PF Max is required")
    @JsonProperty("pf_max")
    private String pfMax;

    @NotEmpty(message = "Food card is required")
    @JsonProperty("food_card")
    private String foodCard;

//    private String nps;

    @JsonProperty("annual_nps_amt")
    private String annualNpsAmt;

    @JsonProperty("nps")
    private String nps;

    @NotNull(message = "Medical insurance is required")
//    @Min(value = 0, message = "Medical insurance must be numeric")
    @JsonProperty("medical_insurance")
    private String medicalInsurance;
    @JsonProperty("bonus")
    private String bonus;

}

