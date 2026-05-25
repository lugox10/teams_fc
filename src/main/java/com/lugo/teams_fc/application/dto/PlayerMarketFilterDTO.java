package com.lugo.teams_fc.application.dto;

import com.lugo.teams_fc.domain.model.PlayingPosition;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.time.LocalDate;

@Data
public class PlayerMarketFilterDTO {

    // =========================
    // BÚSQUEDA GENERAL
    // =========================
    private String query;
    private String sortBy;

    // =========================
    // UBICACIÓN
    // =========================
    private String city;
    private String department;
    private String country;

    // =========================
    // POSICIÓN
    // =========================
    private PlayingPosition position;

    // =========================
    // ESTADÍSTICAS
    // =========================
    private Integer minGoals;
    private Integer minAssists;
    private Integer minParticipations;
    private Integer minScore;

    // =========================
    // EDAD
    // =========================
    private Integer minAge;
    private Integer maxAge;

    // =========================
    // DISTANCIA
    // =========================
    private Integer maxDistanceKm;

    // =========================
    // DISPONIBILIDAD
    // =========================
    private Boolean weekendsAvailable;
    private Boolean weekdaysAvailable;

    // =========================
    // TIPOS DE PARTIDO
    // =========================
    private Boolean acceptsFriendlyMatches;
    private Boolean acceptsTournamentMatches;

    // =========================
    // ESTADO PERFIL
    // =========================
    private Boolean availableOnly;
    private Boolean activeOnly;

    // =========================
    // FECHAS
    // =========================
    private LocalDate availableFrom;
    private LocalDate availableUntil;

    // =========================
    // TEXTO PERFIL
    // =========================
    @Size(max = 150, message = "La descripción no puede superar los 150 caracteres")
    private String description;

    private Integer fee;
}