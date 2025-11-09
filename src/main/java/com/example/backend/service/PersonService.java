package com.example.backend.service;

import com.example.backend.model.*;
import com.example.backend.repo.PersonRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class PersonService {
    private final PersonRepository repo;

    // Получение списка с фильтрацией и сортировкой
    public Page<Person> list(String filterField, String filterValue,
                             String sortField, String sortDir, int page, int size) {
        Pageable pageable = buildPageable(sortField, sortDir, page, size);
        
        if (filterField == null || filterField.isBlank() || filterValue == null || filterValue.isBlank()) {
            return repo.findAll(pageable);
        }

        return applyFilter(filterField, filterValue, pageable);
    }

    // Создание Pageable с сортировкой
    private Pageable buildPageable(String sortField, String sortDir, int page, int size) {
        String field = (sortField == null || sortField.isBlank()) ? "id" : sortField;
        Sort sort = "desc".equalsIgnoreCase(sortDir) 
            ? Sort.by(field).descending() 
            : Sort.by(field).ascending();
        return PageRequest.of(Math.max(page, 0), Math.max(size, 1), sort);
    }

    // Применение фильтра
    private Page<Person> applyFilter(String field, String value, Pageable pageable) {
        return switch (field) {
            case "name" -> repo.findByNameContainingIgnoreCase(value, pageable);
            case "eyeColor" -> repo.findByEyeColor(Color.valueOf(value.toUpperCase()), pageable);
            case "hairColor" -> repo.findByHairColor(Color.valueOf(value.toUpperCase()), pageable);
            case "nationality" -> repo.findByNationality(Country.valueOf(value.toUpperCase()), pageable);
            default -> repo.findAll(pageable);
        };
    }

    // Получение одного объекта
    public Optional<Person> get(Long id) {
        return repo.findById(id);
    }

    // Создание
    @Transactional(isolation = Isolation.SERIALIZABLE)
    public Person create(Person person) {
        if (person.getCoordinates() == null) {
            throw new IllegalArgumentException("Координаты обязательны");
        }
        
        // Проверка уникальности email (бизнес-логика)
        if (person.getEmail() != null && !person.getEmail().isBlank()) {
            if (repo.existsByEmail(person.getEmail())) {
                throw new IllegalArgumentException("Email уже используется: " + person.getEmail());
            }
        }
        
        Person saved = repo.save(person);
        log.info("Создан person id={} name={}", saved.getId(), saved.getName());
        return saved;
    }

    // Обновление
    public Person update(Long id, Person updated) {
        Person existing = repo.findById(id)
            .orElseThrow(() -> new NoSuchElementException("Person не найден"));
        
        // Проверка уникальности email
        if (updated.getEmail() != null && !updated.getEmail().isBlank()) {
            if (repo.existsByEmailAndIdNot(updated.getEmail(), id)) {
                throw new IllegalArgumentException("Email уже используется: " + updated.getEmail());
            }
        }
        
        // Обновляем поля
        existing.setName(updated.getName());
        existing.setEmail(updated.getEmail());
        existing.setEyeColor(updated.getEyeColor());
        existing.setHairColor(updated.getHairColor());
        existing.setHeight(updated.getHeight());
        existing.setBirthday(updated.getBirthday());
        existing.setNationality(updated.getNationality());

        // Обновляем координаты
        updateCoordinates(existing, updated.getCoordinates());
        
        // Обновляем локацию
        updateLocation(existing, updated.getLocation());

        log.info("Обновлён person id={} name={}", existing.getId(), existing.getName());
        return existing;
    }

    private void updateCoordinates(Person existing, Coordinates incoming) {
        if (incoming == null) {
            throw new IllegalArgumentException("Координаты обязательны");
        }
        
        Coordinates coords = existing.getCoordinates();
        if (coords == null) {
            coords = new Coordinates();
            existing.setCoordinates(coords);
        }
        coords.setX(incoming.getX());
        coords.setY(incoming.getY());
    }

    private void updateLocation(Person existing, Location incoming) {
        if (incoming == null) {
            existing.setLocation(null);
            return;
        }
        
        Location location = existing.getLocation();
        if (location == null) {
            location = new Location();
            existing.setLocation(location);
        }
        location.setX(incoming.getX());
        location.setY(incoming.getY());
        location.setZ(incoming.getZ());
    }

    // Удаление
    @Transactional
    public void delete(Long id) {
        repo.deleteById(id);
        log.info("Удалён person id={}", id);
    }

    // Массовое удаление по национальности
    @Transactional
    public int deleteByNationality(Country nationality) {
        int deleted = repo.deleteAllByNationality(nationality);
        log.info("Удалено {} записей с nationality={}", deleted, nationality);
        return deleted;
    }

    // Поиск по росту
    public List<Person> findHeightGreaterThan(int height) {
        return repo.findByHeightGreaterThan(height);
    }

    // Уникальные значения роста
    public List<Float> uniqueHeights() {
        return repo.findAll().stream()
            .map(Person::getHeight)
            .distinct()
            .sorted()
            .toList();
    }

    // Процент людей с определённым цветом волос
    public double hairColorShare(Color hairColor) {
        long total = repo.count();
        if (total == 0) return 0.0;
        long count = repo.countByHairColor(hairColor);
        return (count * 100.0) / total;
    }

    // Количество людей с цветом волос в локации
    public long countHairColorInLocation(Color hairColor, Long locationId) {
        return locationId == null ? 0 : repo.countByHairColorAndLocation_Id(hairColor, locationId);
    }
}
