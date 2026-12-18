package com.iconvert.repository;

import com.iconvert.entity.Inbox;
import com.iconvert.entity.InboxStatus;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;


import java.util.List;
import java.util.UUID;

public interface InboxRepository extends JpaRepository<Inbox, UUID> {

    @Modifying
    @Transactional
    @Query(value = """
        INSERT INTO inbox (message_id, pay_load, key)
        VALUES (:messageId, :payLoad, :key)
        ON CONFLICT (message_id) DO NOTHING
        """, nativeQuery = true)
    int insertWithoutConflict(@Param("messageId") String messageId,
                              @Param("payLoad") String payLoad,
                              @Param("key") String key);

    List<Inbox> findByStatusAndRetryCountLessThan(InboxStatus status,int maxRetry,Pageable pageable);
    List<Inbox> findByStatusAndRetryCountGreaterThan(InboxStatus status,int maxRetry,Pageable pageable);
}