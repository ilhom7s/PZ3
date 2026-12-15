package com.iconvert.entity;

import jakarta.persistence.GenerationType;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.Id;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Column;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "file_converted")
@Getter
@Setter
@NoArgsConstructor
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
public class FileRecord {

    public FileRecord(UUID userId, String fileKey, Instant createdAt, Status status, String originalName) {
        this.userId = userId;
        this.fileKey = fileKey;
        this.createdAt = createdAt;
        this.status = status;
        this.originalName = originalName;
    }

    @Id
    @Column(name = "id", nullable = false)
    @GeneratedValue(strategy = GenerationType.UUID)
    @EqualsAndHashCode.Include
    private UUID id;
    @Column(name = "user_id")
    @EqualsAndHashCode.Include
    private UUID userId;
    @Column(name = "file_key")
    @EqualsAndHashCode.Include
    private String fileKey;
    @Column(name = "original_file_name")
    @EqualsAndHashCode.Include
    private String originalName;
    @Column(name = "minio_path")
    private String minioPath;
    @Column(name = "converted_path")
    @EqualsAndHashCode.Include
    private String convertedPath;
    @Enumerated(EnumType.STRING)
    private Status status;
    @Column(name = "error_message")
    private String errorMessage;
    @Column(name = "created_at")
    private Instant createdAt;
    @Column(name = "updated_at")
    private Instant updatedAt;
}
