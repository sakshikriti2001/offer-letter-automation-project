package com.oit.skillportal.entity;

import javax.persistence.*;

import com.oit.skillportal.constants.OfferStatus;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

@Data
@Entity
@AllArgsConstructor
@NoArgsConstructor
public class Offer extends  BaseEntity{
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private long id;
    private String name;
    private String email;
    private String address;
    @Column(columnDefinition = "text")
    private String salary;
    private LocalDate offerDate;
    private LocalDate joiningDate;
    private String skills;
    private String positionId;
    private String designation;
    @Column(name = "initial_budget")
    private Double initialBudget;

    @Enumerated(EnumType.STRING)
    private OfferStatus status = OfferStatus.OFFER_INITIATED; //default
    private String abortReason;
    private String resume;
   /* private String feedback;*/

    @Column(columnDefinition = "text")
    private String additionalInfo;
    private Integer version;
    @OneToMany(mappedBy = "offer", cascade = CascadeType.PERSIST, fetch = FetchType.LAZY)
    private List<OfferFileMetadata> offerFileMetadataList;

    // Comma-separated feedback file URLs
    @Column(columnDefinition = "text")
    private String feedback;

    // Convenience transient list for easy access
    @Transient
    private List<String> feedbackFileUrlList;

    public List<String> getFeedbackFileUrlList() {
        if (feedback == null || feedback.isEmpty()) return List.of();
        return Arrays.stream(feedback.split("\\s*,\\s*"))
                .collect(Collectors.toList());
    }

    public void setFeedbackFileUrlList(List<String> feedbackFileUrlList) {
        this.feedbackFileUrlList = feedbackFileUrlList;
        this.feedback = String.join(",", feedbackFileUrlList);
    }
}
