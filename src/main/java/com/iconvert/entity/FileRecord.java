package com.iconvert.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "file_converted")
@Getter
@Setter
@NoArgsConstructor
public class FileRecord {
    @Id
    @Column(name = "id", nullable = false)
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    @Column(name = "user_id")
    private UUID userId;
    @Column(name = "file_key")
    private String fileKey;
    @Column(name = "original_file_name")
    private String originalName;
    @Column(name = "minio_path")
    private String minioPath;
    @Column(name = "converted_path")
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
