package com.oit.skillportal.service;

import com.oit.skillportal.constants.AuditActionType;
import com.oit.skillportal.constants.OfferStatus;
import com.oit.skillportal.entity.AuditLog;
import com.oit.skillportal.repository.AuditLogRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

public class AuditLogServiceTest {
    private AuditLogRepository auditLogRepository;
    private AuditLogService auditLogService;

    @BeforeEach
    void setUp() {
        auditLogRepository = mock(AuditLogRepository.class);
        auditLogService = new AuditLogService(auditLogRepository);
    }

    @Test
    @DisplayName("Should save audit log successfully with all fields")
    void testLogAction_Success() {
        // Arrange
        Long offerId = 1L;
        Long workflowId = 100L;
        String performedBy = "adminUser";
        String message = "Offer edited successfully";

        ArgumentCaptor<AuditLog> captor = ArgumentCaptor.forClass(AuditLog.class);

        // Act
        auditLogService.logAction(
                offerId,
                workflowId,
                AuditActionType.EDITED,
                performedBy,
                message,
                OfferStatus.OFFER_INITIATED,
                OfferStatus.OFFER_INITIATED,
                "Some remarks"
        );

        // Assert
        verify(auditLogRepository, times(1)).save(captor.capture());
        AuditLog savedLog = captor.getValue();

        assertEquals(offerId, savedLog.getOfferId());
        assertEquals(workflowId, savedLog.getWorkflowId());
        assertEquals(AuditActionType.EDITED, savedLog.getAction());
        assertEquals(performedBy, savedLog.getPerformedBy(), "performedBy should now be the same as input param");
        assertEquals(message, savedLog.getMessage());
        assertEquals(OfferStatus.OFFER_INITIATED, savedLog.getPreviousStatus());
        assertEquals(OfferStatus.OFFER_INITIATED, savedLog.getNewStatus());
        assertEquals("Some remarks", savedLog.getRemarks());
        assertNotNull(savedLog.getTimestamp());
        assertNotNull(savedLog.getCreatedOn());
    }


    @Test
    @DisplayName("Should save audit log with null remarks")
    void testLogAction_NullRemarks() {
        // Arrange
        ArgumentCaptor<AuditLog> captor = ArgumentCaptor.forClass(AuditLog.class);

        // Act
        auditLogService.logAction(
                2L,
                200L,
                AuditActionType.STATUSCHANGE,
                "testUser",
                "Offer aborted",
                OfferStatus.OFFER_INITIATED,
                OfferStatus.REJECTED,
                null
        );

        // Assert
        verify(auditLogRepository).save(captor.capture());
        AuditLog savedLog = captor.getValue();
        assertNull(savedLog.getRemarks());
    }

    @Test
    @DisplayName("Should save audit log with null workflowId")
    void testLogAction_NullWorkflowId() {
        // Arrange
        ArgumentCaptor<AuditLog> captor = ArgumentCaptor.forClass(AuditLog.class);

        // Act
        auditLogService.logAction(
                3L,
                null,
                AuditActionType.CREATED,
                "system",
                "Offer created",
                null,
                OfferStatus.OFFER_INITIATED,
                "Init"
        );

        // Assert
        verify(auditLogRepository).save(captor.capture());
        AuditLog savedLog = captor.getValue();
        assertNull(savedLog.getWorkflowId());
        assertEquals(AuditActionType.CREATED, savedLog.getAction());
        assertEquals(OfferStatus.OFFER_INITIATED, savedLog.getNewStatus());
    }

    @Test
    @DisplayName("Should save audit log with performedBy preserved from input")
    void testLogAction_PerformedByPreserved() {
        ArgumentCaptor<AuditLog> captor = ArgumentCaptor.forClass(AuditLog.class);

        // Act
        auditLogService.logAction(
                4L,
                400L,
                AuditActionType.EDITED,
                "ignoredUser",
                "Offer updated",
                OfferStatus.OFFER_INITIATED,
                OfferStatus.OFFER_INITIATED,
                "remarks"
        );

        // Assert
        verify(auditLogRepository).save(captor.capture());
        AuditLog savedLog = captor.getValue();

        assertEquals("ignoredUser", savedLog.getPerformedBy(), "Service should now store performedBy value from param");
        assertEquals("Offer updated", savedLog.getMessage());
        assertEquals("remarks", savedLog.getRemarks());
    }


    @Test
    @DisplayName("Should set timestamp and createdOn")
    void testLogAction_TimestampsSet() {
        ArgumentCaptor<AuditLog> captor = ArgumentCaptor.forClass(AuditLog.class);

        // Act
        auditLogService.logAction(
                5L,
                500L,
                AuditActionType.CREATED,
                "system",
                "Created offer",
                null,
                OfferStatus.OFFER_INITIATED,
                null
        );

        // Assert
        verify(auditLogRepository).save(captor.capture());
        AuditLog savedLog = captor.getValue();

        assertNotNull(savedLog.getTimestamp());
        assertNotNull(savedLog.getCreatedOn());

        LocalDateTime now = LocalDateTime.now();
        assertTrue(savedLog.getTimestamp().isBefore(now.plusSeconds(2)));
    }

    @Test
    @DisplayName("Should throw runtime exception when repository save fails")
    void testLogAction_RepositoryFailure() {
        // Arrange
        doThrow(new RuntimeException("DB error")).when(auditLogRepository).save(any(AuditLog.class));

        // Act & Assert
        assertThrows(RuntimeException.class, () ->
                auditLogService.logAction(
                        6L,
                        600L,
                        AuditActionType.DELETED,
                        "system",
                        "Rejected offer",
                        OfferStatus.OFFER_INITIATED,
                        OfferStatus.REJECTED,
                        "remarks"
                )
        );
    }
}
