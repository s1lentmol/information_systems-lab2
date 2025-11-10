package com.example.backend.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.ZonedDateTime;

@Entity
@Table(name = "persons")
@Getter
@Setter
@NoArgsConstructor
public class Person {
    private static final int NAME_MAX_LENGTH = 255;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank(message = "{person.name.notBlank}")
    @Size(max = NAME_MAX_LENGTH, message = "{person.name.size}")
    @Column(nullable = false, length = NAME_MAX_LENGTH)
    private String name;

    @Column(length = 255)
    private String email;

    @NotNull
    @OneToOne(cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "coordinates_id", nullable = false)
    private Coordinates coordinates;

    @Column(nullable = false)
    private ZonedDateTime creationDate;

    @NotNull
    @Enumerated(EnumType.STRING)
    private Color eyeColor;

    @NotNull
    @Enumerated(EnumType.STRING)
    private Color hairColor;

    @OneToOne(cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "location_id")
    private Location location;

    @Min(value = 1, message = "Рост должен быть не менее 1")
    private float height;

    private LocalDate birthday;

    @NotNull(message = "Национальность обязательна")
    @Enumerated(EnumType.STRING)
    private Country nationality;

    @PrePersist
    public void prePersist() {
        if (creationDate == null) {
            creationDate = ZonedDateTime.now();
        }
    }
}
