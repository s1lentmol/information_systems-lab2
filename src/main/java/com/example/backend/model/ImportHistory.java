package com.example.backend.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import lombok.Builder;

import java.time.ZonedDateTime;

@Entity
@Table(name = "import_history")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ImportHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    @Enumerated(EnumType.STRING)
    private ImportStatus status;

    @Column(nullable = false)
    private String filename;

    @Column(nullable = false)
    private ZonedDateTime startTime;

    @Column
    private ZonedDateTime endTime;

    @Column
    private Integer addedObjectsCount;

    @Column(length = 2000)
    private String errorMessage;

    @Column
    private Long durationMs;

    @Column
    private Integer workersUsed;

    @PrePersist
    public void prePersist() {
        if (startTime == null) {
            startTime = ZonedDateTime.now();
        }
        if (status == null) {
            status = ImportStatus.IN_PROGRESS;
        }
    }

    public enum ImportStatus {
        IN_PROGRESS,
        SUCCESS,
        FAILED
    }
}
