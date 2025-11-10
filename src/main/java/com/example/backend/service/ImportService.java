package com.example.backend.service;

import com.example.backend.model.*;
import com.example.backend.repo.ImportHistoryRepository;
import com.example.backend.web.dto.PersonImportDto;
import com.example.backend.ws.PersonChangePublisher;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import jakarta.validation.Validator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

@Service
@Slf4j
@RequiredArgsConstructor
public class ImportService {

    private final ImportHistoryRepository importHistoryRepository;
    private final Validator validator;
    private final PersonChangePublisher personChangePublisher;
    private final PersonService personService;
    
    private final ObjectMapper objectMapper = new ObjectMapper().registerModule(new JavaTimeModule());
    private final Semaphore importLimit = new Semaphore(2);
    
    private static final int SLOW_THRESHOLD_MS = 3000;
    private static final int MAX_WORKERS = 4;
    private static final int BATCH_SIZE = 500;

    // Запуск импорта в фоновом режиме
    public CompletableFuture<ImportHistory> importPersonsAsync(byte[] fileBytes, String filename, Long historyId) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                importLimit.acquire(); // Ждём свободный слот (макс 2 импорта одновременно)
                log.info("[START] Импорт файла: {}", filename);
                return doImport(fileBytes, filename, historyId);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new RuntimeException("Импорт прерван", e);
            } finally {
                importLimit.release();
            }
        });
    }

    // Основная логика импорта
    private ImportHistory doImport(byte[] fileBytes, String filename, Long historyId) {
        ImportHistory history = importHistoryRepository.findById(historyId)
                .orElseThrow(() -> new RuntimeException("История импорта не найдена"));
        
        long startTime = System.currentTimeMillis();

        try {
            // 1. Парсим JSON
            List<PersonImportDto> dtos = objectMapper.readValue(fileBytes, new TypeReference<>() {});
            log.info("[PARSE] Прочитано объектов: {}", dtos.size());
            
            // 2. Валидируем все объекты
            validateAll(dtos);
            
            // 3. Обрабатываем с возможным масштабированием воркеров
            int workersUsed = processWithScaling(dtos, startTime);
            
            // 4. Сохраняем успешный результат
            saveSuccess(history, dtos.size(), workersUsed, startTime);
            personChangePublisher.publishBulkChange();
            
            log.info("[SUCCESS] Импортировано: {}, воркеров: {}, время: {} мс", 
                    dtos.size(), workersUsed, history.getDurationMs());
            return history;
            
        } catch (Exception e) {
            log.error("[ERROR] Ошибка импорта {}: {}", filename, e.getMessage());
            saveError(history, e, startTime);
            return history;
        }
    }

    // Обработка с автоматическим масштабированием воркеров
    private int processWithScaling(List<PersonImportDto> dtos, long startTime) throws Exception {
        List<List<PersonImportDto>> batches = split(dtos, BATCH_SIZE);
        log.info("[PROCESS] Объектов: {}, батчей: {}", dtos.size(), batches.size());
        
        int workers = 1; // Начинаем с 1 воркера
        ExecutorService executor = createNamedThreadPool(1);
        log.info("[THREAD-POOL] Создан пул воркеров: {} потоков", workers);
        boolean scaled = false;
        
        try {
            for (List<PersonImportDto> batch : batches) {
                // Если импорт идёт дольше 3 сек, увеличиваем воркеров до MAX_WORKERS
                if (!scaled && System.currentTimeMillis() - startTime > SLOW_THRESHOLD_MS) {
                    log.warn("[SCALE] Увеличили воркеров до {}", MAX_WORKERS);
                    log.warn("[THREAD-POOL] Останавливаем пул с {} воркерами", workers);
                    executor.shutdown();
                    executor.awaitTermination(1, TimeUnit.SECONDS);
                    workers = MAX_WORKERS;
                    executor = createNamedThreadPool(MAX_WORKERS);
                    log.info("[THREAD-POOL] Создан новый пул: {} воркеров", MAX_WORKERS);
                    scaled = true;
                }
                
                // Обрабатываем батч параллельно
                List<Person> persons = processBatch(batch, executor);
                saveBatch(persons);
            }
            
            log.info("[DONE] Использовано воркеров: {}, время: {} мс", 
                    workers, System.currentTimeMillis() - startTime);
            return workers;
        } finally {
            log.info("[THREAD-POOL] Завершаем пул воркеров");
            executor.shutdown();
            executor.awaitTermination(10, TimeUnit.SECONDS);
        }
    }

    // Параллельная обработка одного батча
    private List<Person> processBatch(List<PersonImportDto> batch, ExecutorService executor) throws Exception {
        log.info("[BATCH] Обработка батча: {} объектов", batch.size());
        
        List<Callable<Person>> tasks = new ArrayList<>();
        for (int i = 0; i < batch.size(); i++) {
            final int index = i;
            final PersonImportDto dto = batch.get(i);
            tasks.add(() -> {
                String threadName = Thread.currentThread().getName();
                //log.debug("[{}] Начинаю обработку объекта #{}: {}", threadName, index, dto.getName());
                Person person = convertToEntity(dto);
                log.debug("[{}] Завершил обработку объекта #{}: {}", threadName, index, dto.getName());
                return person;
            });
        }
        
        List<Person> result = new ArrayList<>();
        for (Future<Person> future : executor.invokeAll(tasks)) {
            result.add(future.get());
        }
        
        log.info("[BATCH] Батч обработан, собираем результаты");
        return result;
    }

    // Валидация всех объектов
    private void validateAll(List<PersonImportDto> dtos) {
        List<String> errors = new ArrayList<>();
        
        for (int i = 0; i < dtos.size(); i++) {
            var violations = validator.validate(dtos.get(i));
            if (!violations.isEmpty()) {
                String errorMsg = violations.stream()
                        .map(v -> v.getMessage())
                        .reduce((a, b) -> a + ", " + b)
                        .orElse("");
                errors.add("Объект " + (i + 1) + ": " + errorMsg);
            }
        }
        
        if (!errors.isEmpty()) {
            throw new IllegalArgumentException("Ошибки валидации:\n" + String.join("\n", errors));
        }
    }

    // Конвертация DTO в Entity
    private Person convertToEntity(PersonImportDto dto) {
        // Имитация сложной обработки
        try {
            Thread.sleep(0, 100000); // 100 микросекунд
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        
        Person person = new Person();
        person.setName(dto.getName());
        person.setEmail(dto.getEmail());
        person.setEyeColor(dto.getEyeColor());
        person.setHairColor(dto.getHairColor());
        person.setHeight(dto.getHeight());
        person.setBirthday(dto.getBirthday());
        person.setNationality(dto.getNationality());

        Coordinates coords = new Coordinates();
        coords.setX(dto.getCoordinates().getX());
        coords.setY(dto.getCoordinates().getY());
        person.setCoordinates(coords);

        if (dto.getLocation() != null) {
            Location loc = new Location();
            loc.setX(dto.getLocation().getX());
            loc.setY(dto.getLocation().getY());
            loc.setZ(dto.getLocation().getZ());
            person.setLocation(loc);
        }

        return person;
    }

    // Сохранение батча в БД с проверкой уникальности email
    @Transactional
    public void saveBatch(List<Person> persons) {
        List<String> errors = new ArrayList<>();
        int savedCount = 0;
        
        for (int i = 0; i < persons.size(); i++) {
            Person person = persons.get(i);
            try {
                personService.create(person);
                savedCount++;
            } catch (IllegalArgumentException e) {
                // Пропускаем объект с дублирующимся email
                String errorMsg = String.format("Объект %d (%s): %s", 
                    i + 1, person.getName(), e.getMessage());
                errors.add(errorMsg);
                log.warn("[IMPORT] Пропущен объект с дублирующимся email: {}", errorMsg);
            }
        }
        
        if (!errors.isEmpty()) {
            String errorSummary = String.format(
                "Импортировано %d из %d объектов. Пропущено %d из-за дублирующихся email:\n%s",
                savedCount, persons.size(), errors.size(), String.join("\n", errors)
            );
            throw new IllegalArgumentException(errorSummary);
        }
        
        log.info("[IMPORT] Успешно сохранено {} объектов в батче", savedCount);
    }

    // Создание записи истории импорта
    @Transactional
    public ImportHistory createInitialHistory(String filename) {
        return importHistoryRepository.save(ImportHistory.builder()
                .filename(filename)
                .status(ImportHistory.ImportStatus.IN_PROGRESS)
                .workersUsed(1)
                .build());
    }

    // Сохранение успешного результата
    @Transactional
    public void saveSuccess(ImportHistory history, int count, int workers, long startTime) {
        history.setStatus(ImportHistory.ImportStatus.SUCCESS);
        history.setAddedObjectsCount(count);
        history.setWorkersUsed(workers);
        history.setEndTime(ZonedDateTime.now());
        history.setDurationMs(System.currentTimeMillis() - startTime);
        importHistoryRepository.save(history);
        personChangePublisher.publishImportUpdate();
    }

    // Сохранение ошибки
    @Transactional
    public void saveError(ImportHistory history, Exception e, long startTime) {
        history.setStatus(ImportHistory.ImportStatus.FAILED);
        history.setErrorMessage(e.getMessage());
        history.setEndTime(ZonedDateTime.now());
        history.setDurationMs(System.currentTimeMillis() - startTime);
        importHistoryRepository.save(history);
        personChangePublisher.publishImportUpdate();
    }

    // Получение истории импортов
    public List<ImportHistory> getImportHistory() {
        return importHistoryRepository.findAllByOrderByStartTimeDesc();
    }

    // Разбивка списка на батчи
    private <T> List<List<T>> split(List<T> list, int batchSize) {
        List<List<T>> batches = new ArrayList<>();
        for (int i = 0; i < list.size(); i += batchSize) {
            batches.add(list.subList(i, Math.min(i + batchSize, list.size())));
        }
        return batches;
    }
    
    private ExecutorService createNamedThreadPool(int nThreads) {
        ThreadFactory namedThreadFactory = new ThreadFactory() {
            private final AtomicInteger threadNumber = new AtomicInteger(1);
            
            @Override
            public Thread newThread(Runnable r) {
                Thread thread = new Thread(r);
                thread.setName("ImportWorker-" + threadNumber.getAndIncrement());
                return thread;
            }
        };
        
        return Executors.newFixedThreadPool(nThreads, namedThreadFactory);
    }
}
