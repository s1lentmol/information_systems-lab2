package com.example.backend.repo;

import com.example.backend.model.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface PersonRepository extends JpaRepository<Person, Long> {

    // Фильтрация
    Page<Person> findByNameContainingIgnoreCase(String name, Pageable pageable);
    Page<Person> findByEyeColor(Color color, Pageable pageable);
    Page<Person> findByHairColor(Color color, Pageable pageable);
    Page<Person> findByNationality(Country country, Pageable pageable);

    // Проверка уникальности email
    boolean existsByEmail(String email);
    boolean existsByEmailAndIdNot(String email, Long id);

    // Спец-операции
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("DELETE FROM Person p WHERE p.nationality = :nat")
    int deleteAllByNationality(@Param("nat") Country nationality);

    List<Person> findByHeightGreaterThan(float height);
    long countByHairColor(Color hairColor);
    long countByHairColorAndLocation_Id(Color hairColor, Long locationId);
}
