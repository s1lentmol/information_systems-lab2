package com.example.backend.web;

import com.example.backend.model.*;
import com.example.backend.service.PersonService;
import com.example.backend.web.dto.PageResponse;
import com.example.backend.ws.PersonChangePublisher;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/api/persons")
@CrossOrigin(origins = "*")
@RequiredArgsConstructor
public class PersonController {
    private final PersonService service;
    private final PersonChangePublisher publisher;

    @GetMapping
    public ResponseEntity<PageResponse<Person>> list(
            @RequestParam(required = false) String filterField,
            @RequestParam(required = false) String filterValue,
            @RequestParam(required = false) String sort,
            @RequestParam(required = false) String dir,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        try {
            Page<Person> persons = service.list(filterField, filterValue, sort, dir, page, size);
            return ResponseEntity.ok(new PageResponse<>(persons));
        } catch (IllegalArgumentException ex) {
            log.warn("Некорректный фильтр: {}", ex.getMessage());
            return ResponseEntity.badRequest().build();
        }
    }

    @GetMapping("/{id}")
    public ResponseEntity<Person> getOne(@PathVariable Long id) {
        return service.get(id)
            .map(ResponseEntity::ok)
            .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping
    public ResponseEntity<?> create(@Valid @RequestBody Person person) {
        try {
            Person created = service.create(person);
            publisher.broadcastChange();
            return ResponseEntity.status(HttpStatus.CREATED).body(created);
        } catch (Exception ex) {
            log.error("Ошибка создания: {}", ex.getMessage());
            return ResponseEntity.badRequest()
                .body(Map.of("error", ex.getMessage()));
        }
    }

    @PutMapping("/{id}")
    public ResponseEntity<?> update(@PathVariable Long id, @Valid @RequestBody Person person) {
        try {
            Person updated = service.update(id, person);
            publisher.broadcastChange();
            return ResponseEntity.ok(updated);
        } catch (Exception ex) {
            log.error("Ошибка обновления: {}", ex.getMessage());
            return ResponseEntity.badRequest()
                .body(Map.of("error", ex.getMessage()));
        }
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        try {
            service.delete(id);
            publisher.broadcastChange();
            return ResponseEntity.noContent().build();
        } catch (Exception ex) {
            log.error("Ошибка удаления: {}", ex.getMessage());
            return ResponseEntity.notFound().build();
        }
    }

    @GetMapping("/reference-data")
    public ResponseEntity<Map<String, Object>> getReferenceData() {
        return ResponseEntity.ok(Map.of(
            "colors", Color.values(),
            "countries", Country.values()
        ));
    }
}
