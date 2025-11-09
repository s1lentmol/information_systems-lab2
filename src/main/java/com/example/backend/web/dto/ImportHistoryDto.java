package com.example.backend.web.dto;

import com.example.backend.model.ImportHistory;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.ZonedDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ImportHistoryDto {
    private Long id;
    private ImportHistory.ImportStatus status;
    private String filename;
    private ZonedDateTime startTime;
    private ZonedDateTime endTime;
    private Integer addedObjectsCount;
    private String errorMessage;
    private Long durationMs;
    private Integer workersUsed;

    public static ImportHistoryDto fromEntity(ImportHistory entity) {
        return ImportHistoryDto.builder()
                .id(entity.getId())
                .status(entity.getStatus())
                .filename(entity.getFilename())
                .startTime(entity.getStartTime())
                .endTime(entity.getEndTime())
                .addedObjectsCount(entity.getAddedObjectsCount())
                .errorMessage(entity.getErrorMessage())
                .durationMs(entity.getDurationMs())
                .workersUsed(entity.getWorkersUsed())
                .build();
    }
}
