package com.iconvert.repository;

import com.iconvert.entity.Inbox;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;


import java.util.List;
import java.util.UUID;

public interface InboxRepository extends JpaRepository<Inbox, UUID> {
    boolean existsByMessageId(String messageId);
    List<Inbox> findByProceedFalseAndRetryCountLessThan(int maxRetry, Pageable pageable);
}