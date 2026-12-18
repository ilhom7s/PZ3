package com.iconvert.entity;

import jakarta.persistence.EnumType;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.Id;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Column;
import jakarta.persistence.Enumerated;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "inbox")
@Getter
@Setter
@NoArgsConstructor
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
public class Inbox {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", nullable = false)
    private UUID id;
    @EqualsAndHashCode.Include
    @Column(name = "message_id",nullable = false,unique = true,updatable = false)
    private String messageId;
    @Column(name = "received_at")
    private Instant receivedAt = Instant.now();
    @Column(name = "retry_count")
    private int retryCount = 0;
    @Column(name = "last_retry_attempt")
    private Instant lastRetryAttempt;
    @Column(name = "pay_load",nullable = false,unique = true)
    @EqualsAndHashCode.Include
    private String payLoad;
    @Column(name = "status")
    @Enumerated(EnumType.STRING)
    private InboxStatus status = InboxStatus.NEW;
    @Column(name = "proceed_at")
    private Instant proceedAt;
    @Column(name = "key",nullable = false,unique = true)
    private String key;
}
