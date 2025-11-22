package com.oit.skillportal.service;

import com.oit.skillportal.constants.AuditActionType;
import com.oit.skillportal.constants.OfferStatus;
import com.oit.skillportal.entity.AuditLog;
import com.oit.skillportal.repository.AuditLogRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class AuditLogService {

    private final AuditLogRepository auditLogRepository;


    public Page<AuditLog> getAuditLogs(int page, int size) {
        PageRequest pageable = PageRequest.of(page, size);
        return auditLogRepository.findAllByOrderByIdDesc(pageable);
    }

    public void logAction(Long offerId,
                          Long workflowId,
                          AuditActionType action,
                          String performedBy,
                          String message,
                          OfferStatus previousStatus,
                          OfferStatus newStatus,
                          String remarks) {

        AuditLog log = AuditLog.builder()
                .offerId(offerId)
                .workflowId(workflowId)
                .action(action)
                .performedBy(performedBy)
                .message(message)
                .previousStatus(previousStatus)
                .newStatus(newStatus)
                .remarks(remarks)
                .timestamp(LocalDateTime.now())
                .createdOn(LocalDateTime.now())
                .build();

        auditLogRepository.save(log);
    }

}
