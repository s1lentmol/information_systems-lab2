package com.example.backend.web.dto;

import com.example.backend.model.Color;
import com.example.backend.model.Country;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDate;

@Data
public class PersonImportDto {
    
    @NotBlank(message = "Имя обязательно")
    private String name;

    private String email;

    @NotNull(message = "Координаты обязательны")
    @Valid
    private CoordinatesDto coordinates;

    @NotNull(message = "Цвет глаз обязателен")
    private Color eyeColor;

    @NotNull(message = "Цвет волос обязателен")
    private Color hairColor;

    @Valid
    private LocationDto location;

    @Min(value = 1, message = "Рост должен быть не менее 1")
    private float height;

    private LocalDate birthday;

    @NotNull(message = "Национальность обязательна")
    private Country nationality;

    @Data
    public static class CoordinatesDto {
        @NotNull(message = "Координата X обязательна")
        private Float x;

        @NotNull(message = "Координата Y обязательна")
        private Float y;
    }

    @Data
    public static class LocationDto {
        @NotNull(message = "Координата X локации обязательна")
        private Double x;

        @NotNull(message = "Координата Y локации обязательна")
        private Float y;

        @NotNull(message = "Координата Z локации обязательна")
        private Float z;
    }
}
