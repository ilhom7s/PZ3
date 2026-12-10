package com.iconvert.repository;

import com.iconvert.entity.OutBox;
import com.iconvert.entity.OutBoxStatus;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface OutBoxRepository extends JpaRepository<OutBox, UUID> {
    @Query("SELECT s FROM OutBox s WHERE s.status = :status AND s.retryCount <= :maxRetry")
    List<OutBox> findByStatusAndRetryCountLessThan(@Param("status") OutBoxStatus status, @Param("maxRetry") int maxRetry,Pageable pageable);
    @Query("SELECT s FROM Outbox s WHERE s.status = :status AND s.retryCount > :maxRetry")
    List<OutBox> findByStatusNewAndRetryCountGreaterThan(@Param("status") OutBoxStatus status,@Param("maxRetry") int maxRetry,Pageable pageable);
    @Query("SELECT s FROM Outbox s WHERE s.status = :status")
    List<OutBox> findByStatusIsSent(@Param("status") OutBoxStatus status,Pageable pageable);

}