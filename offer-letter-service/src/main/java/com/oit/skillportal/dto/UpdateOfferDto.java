package com.oit.skillportal.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.oit.skillportal.constants.OfferStatus;
import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

import javax.persistence.EnumType;
import javax.persistence.Enumerated;
import javax.validation.Valid;
import javax.validation.constraints.AssertTrue;
import javax.validation.constraints.Email;
import javax.validation.constraints.NotEmpty;
import javax.validation.constraints.NotNull;
import java.time.LocalDate;

@Data
public class UpdateOfferDto {

    @NotNull(message = "Id is required")
    private Long id;

    @NotEmpty(message = "Name is required")
    private String name;

    @NotNull(message = "Email is required")
    @Email
    private String email;

    @NotEmpty(message = "Address is required")
    private String address;

    @NotNull(message = "Offer Date is required")
    @JsonProperty("offer_date")
    @JsonFormat(pattern = "yyyy-MM-dd")
    @DateTimeFormat(pattern = "yyyy-MM-dd")
    private LocalDate offerDate;

    @NotNull(message = "Joining Date is required")
    @JsonProperty("joining_date")
    @JsonFormat(pattern = "yyyy-MM-dd")
    @DateTimeFormat(pattern = "yyyy-MM-dd")
    private LocalDate joiningDate;

    @AssertTrue(message = "Joining date must be after offer date")
    @JsonIgnore
    public boolean isJoiningDateAfterOfferDate() {
        if (offerDate == null || joiningDate == null) {
            return true;
        }
        return joiningDate.isAfter(offerDate);
    }

    @NotEmpty(message = "Resume is required")
    private String resume;

    @NotEmpty(message = "Feedback is required")
    private String feedback;

    @NotEmpty(message = "Skill is required")
    private String skills;

    @NotEmpty(message = "Position is required")
    @JsonProperty("position_id")
    private String positionId;

    @NotEmpty(message = "Designation is required")
    private String designation;

    @Enumerated(EnumType.STRING)
    private OfferStatus status;

    private String abortReason;

    private String salary;

    @Valid
    @NotNull(message = "Additional Info is required")
    @JsonProperty("additional_info")
    private AdditionalInfoDto additionalInfo;
}
