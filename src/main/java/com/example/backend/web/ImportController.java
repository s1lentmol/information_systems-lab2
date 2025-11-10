package com.example.backend.web;

import com.example.backend.model.ImportHistory;
import com.example.backend.service.ImportService;
import com.example.backend.web.dto.ImportHistoryDto;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/import")
@RequiredArgsConstructor
@Slf4j
public class ImportController {

    private final ImportService importService;

    /**
     * Импорт персон из JSON файла (асинхронный)
     */
    @PostMapping("/persons")
    public ResponseEntity<ImportHistoryDto> importPersons(@RequestParam("file") MultipartFile file) {
        if (file.isEmpty()) {
            return ResponseEntity.badRequest().build();
        }

        if (!file.getOriginalFilename().endsWith(".json")) {
            return ResponseEntity.badRequest().body(
                    ImportHistoryDto.builder()
                            .errorMessage("Поддерживается только формат JSON")
                            .build()
            );
        }

        log.info("Получен запрос на импорт файла: {}, размер: {} байт", 
                file.getOriginalFilename(), file.getSize());

        try {
            byte[] fileBytes = file.getBytes();
            String filename = file.getOriginalFilename();

            // Создаем начальную запись истории
            ImportHistory history = importService.createInitialHistory(filename);

            // Запускаем асинхронный импорт с байтами файла
            importService.importPersonsAsync(fileBytes, filename, history.getId());

            // Возвращаем сразу начальную запись с IN_PROGRESS
            return ResponseEntity.status(HttpStatus.ACCEPTED)
                    .body(ImportHistoryDto.fromEntity(history));
        } catch (Exception e) {
            log.error("Ошибка при чтении файла: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(ImportHistoryDto.builder()
                            .errorMessage("Ошибка при чтении файла: " + e.getMessage())
                            .build());
        }
    }

    /**
     * Получение истории импорта
     */
    @GetMapping("/history")
    public ResponseEntity<List<ImportHistoryDto>> getImportHistory() {
        List<ImportHistory> history = importService.getImportHistory();
        List<ImportHistoryDto> dtos = history.stream()
                .map(ImportHistoryDto::fromEntity)
                .collect(Collectors.toList());
        return ResponseEntity.ok(dtos);
    }

    /**
     * Получение конкретной записи истории по ID
     */
    @GetMapping("/history/{id}")
    public ResponseEntity<ImportHistoryDto> getImportHistoryById(@PathVariable Long id) {
        return importService.getImportHistory().stream()
                .filter(h -> h.getId().equals(id))
                .findFirst()
                .map(ImportHistoryDto::fromEntity)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }
}
