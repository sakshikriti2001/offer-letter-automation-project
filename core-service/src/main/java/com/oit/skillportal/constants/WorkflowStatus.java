package com.oit.skillportal.constants;

public enum WorkflowStatus {

    PENDING("Pending"),      // Waiting for first level approval
    PENDING_L1_APPROVAL("PENDING L1 APPROVAL"),
    PENDING_L2_APPROVAL("PENDING L2 APPROVAL"),
    APPROVED("Approved"),
    REJECTED("Rejected"),
    ON_HOLD("On Hold"),
    OFFER_LETTER_SENT("Offer Letter Sent"),
    OFFER_INITIATED("offer_initiated"),
    IN_PROGRESS("in_progress"),
    REJECTED_BY_L1("REJECTED_BY_L1"),
    REJECTED_BY_L2("REJECTED_BY_L2"),
    APPROVED_BY_L2("APPROVED_BY_L2"),
    APPROVED_BY_L1("APPROVED_BY_L1"),
    EMAIL_SENT("EMAIL_SENT");


    private final String label;

    WorkflowStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}

