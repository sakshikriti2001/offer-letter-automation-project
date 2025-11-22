package com.oit.skillportal.repository;

import com.oit.skillportal.entity.AuditLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {
    List<AuditLog> findByOfferIdOrderByTimestampDesc(Long offerId);

    // Fetch logs by offerId
    List<AuditLog> findByOfferId(Long offerId);

    Page<AuditLog> findAllByOrderByIdDesc(Pageable pageable);
}
