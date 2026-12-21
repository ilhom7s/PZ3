package com.iconvert.entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.Id;
import jakarta.persistence.Column;
import jakarta.persistence.Enumerated;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.UuidGenerator;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "inbox")
@Getter
@Setter
@NoArgsConstructor
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
public class Inbox {

    public Inbox(String key, String payLoad, String messageId, InboxStatus status) {
        this.key = key;
        this.payLoad = payLoad;
        this.messageId = messageId;
        this.status = status;
    }

    @Id
    @UuidGenerator(style = UuidGenerator.Style.VERSION_7)
    @Column(name = "id", nullable = false)
    private UUID id;
    @EqualsAndHashCode.Include
    @Column(name = "message_id",nullable = false,unique = true,updatable = false)
    private String messageId;
    @Column(name = "received_at",nullable = false)
    private Instant receivedAt = Instant.now();
    @Column(name = "retry_count")
    private int retryCount = 0;
    @Column(name = "last_retry_attempt")
    private Instant lastRetryAttempt;
    @Column(name = "pay_load",nullable = false,unique = true)
    @EqualsAndHashCode.Include
    private String payLoad;
    @Column(name = "status",nullable = false)
    @Enumerated(EnumType.STRING)
    private InboxStatus status = InboxStatus.NEW;
    @Column(name = "proceed_at")
    private Instant proceedAt;
    @Column(name = "key",nullable = false,unique = true)
    private String key;
}
