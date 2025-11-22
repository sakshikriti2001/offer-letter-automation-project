package com.oit.skillportal.entity;

import com.oit.skillportal.constants.AuditActionType;
import com.oit.skillportal.constants.OfferStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import javax.persistence.*;
import java.time.LocalDateTime;

@Entity
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class AuditLog {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long offerId;
    private Long workflowId;
    @Enumerated(EnumType.STRING)
    private AuditActionType action;
    private String performedBy;
    private String message;
    private LocalDateTime timestamp;
    @Enumerated(EnumType.STRING)
    private OfferStatus previousStatus;
    @Enumerated(EnumType.STRING)
    private OfferStatus newStatus;
    private String remarks;
    private LocalDateTime createdOn;
}
