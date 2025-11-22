package com.oit.skillportal.constants;

import com.fasterxml.jackson.annotation.JsonValue;
import lombok.Getter;

import java.util.Arrays;

public enum OfferStatus {

    OFFER_INITIATED("offer_initiated"),
    IN_PROGRESS("in_progress"),
    APPROVED("approved"),
    REJECTED("rejected"),
    PENDING("Pending"),
    PENDING_L1_APPROVAL("pending_L1_approval"),
    REJECTED_BY_L1("REJECTED_BY_L1"),
    PENDING_L2_APPROVAL("PENDING_L2_APPROVAL"),
    REJECTED_BY_L2("REJECTED_BY_L2"),
    APPROVED_BY_L2("APPROVED_BY_L2"),
    OFFER_LETTER_SENT("OFFER_LETTER_SENT"),
    EMAIL_SENT("EMAIL_SENT"),
    ABORTED("ABORTED");

    private String status;

    OfferStatus(String status){
        this.status = status;
    }

    @JsonValue
    public String getStatus() {
        return status;
    }

    public static OfferStatus fromValue(String status) {
        return Arrays.stream(values())
                .filter(s -> s.status.equalsIgnoreCase(status))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Invalid status: " + status));
    }
}
