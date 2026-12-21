package com.iconvert.repository;
import com.github.f4b6a3.uuid.UuidCreator;
import com.iconvert.entity.Inbox;
import com.iconvert.entity.InboxStatus;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.UUID;

public interface InboxRepository extends JpaRepository<Inbox, UUID> {


    @Modifying
    @Query(value = """
            INSERT INTO inbox (id, message_id, pay_load, key)
            VALUES (:id, :messageId, :payLoad, :key)
            ON CONFLICT DO NOTHING
            """, nativeQuery = true)
    int insertWithoutConflict(@Param("id") UUID id,
                              @Param("messageId") String messageId,
                              @Param("payLoad") String payLoad,
                              @Param("key") String key);

    default int insertWithoutConflict(String messageId, String payLoad, String key) {
        return insertWithoutConflict(UuidCreator.getTimeOrderedEpoch(), messageId, payLoad, key);
    }
    List<Inbox> findByStatusAndRetryCountLessThan(InboxStatus status,int maxRetry,Pageable pageable);
    List<Inbox> findByStatusAndRetryCountGreaterThan(InboxStatus status,int maxRetry,Pageable pageable);
}