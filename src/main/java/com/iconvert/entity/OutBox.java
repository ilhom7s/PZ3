package com.iconvert.entity;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Column;
import jakarta.persistence.Enumerated;
import jakarta.persistence.EnumType;
import jakarta.persistence.Table;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.UuidGenerator;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "outbox")
@Getter
@Setter
@NoArgsConstructor
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
public class OutBox {

    public OutBox(Instant createdAt, OutBoxStatus status, String key, String payLoad) {
        this.createdAt = createdAt;
        this.status = status;
        this.key = key;
        this.payLoad = payLoad;
    }

    @Id
    @UuidGenerator(style = UuidGenerator.Style.VERSION_7)
    @Column(name = "id", nullable = false)
    private UUID id;
    @Column(name = "pay_load",unique = true,nullable = false)
    @EqualsAndHashCode.Include
    private String payLoad;
    @Enumerated(EnumType.STRING)
    @Column(name = "status",nullable = false)
    private OutBoxStatus status;
    @Column(name = "created_at",nullable = false)
    private Instant createdAt;
    @Column(name = "sent_at")
    private Instant sentAt;
    @Column(name = "retry_count")
    private int retryCount = 0;
    @Column(name = "last_retry_attempt")
    private Instant lastRetryAttempt;
    @Column(name = "user_id")
    @EqualsAndHashCode.Include
    //здесь наверное будет связь если в дальнейщих заданиях будет создаваться таблица users
    private UUID userId;
    @Column(name = "key",unique = true,nullable = false)
    @EqualsAndHashCode.Include
    private String key;


}
