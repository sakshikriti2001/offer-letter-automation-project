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
    import java.util.List;

    @Data
    public class CreateOfferDto {
        private long id;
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

        // Changed: from single String to List<String>
        @NotEmpty(message = "Feedback file URLs are required")
        @JsonProperty("feedback_files")
        private List<String> feedbackFileUrls;

        @NotEmpty(message = "Skill is required")
        private String skills;

        @NotEmpty(message = "Position is required")
        @JsonProperty("position_id")
        private String positionId;

        private String designation;

        private Double initialBudget;


        @Enumerated(EnumType.STRING)
        private OfferStatus status;

        private String abortReason;

    //    @NotEmpty(message = "Workflow id is required")
    //    @JsonProperty("workflow_id")
    //    private String workFlowId;

        @NotEmpty(message = "Secret is required")
        @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
        private String secret;

        @Valid
        @NotNull(message = "Salary Info is required")
        @JsonProperty(value = "salary_info")
        private SalaryInfoDto salaryInfo;

        @JsonProperty("bonus_date")
        @JsonFormat(pattern = "yyyy-MM-dd")
        @DateTimeFormat(pattern = "yyyy-MM-dd")
        private LocalDate bonusDate;

        private String salary;

        @Valid
        @NotNull(message = "Additional Info is required")
        @JsonProperty("additional_info")
        private AdditionalInfoDto additionalInfo;

        private String createdBy;
        private Long workflowId;
        // Add this
        private List<OfferFileMetadataDto> files;


    }
