package com.oit.skillportal.repository;

import com.oit.skillportal.entity.PositionTracker;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface PositionTrackerRepository extends JpaRepository<PositionTracker, Long> {
    
    Optional<PositionTracker> findByJobId(String jobId);



}
