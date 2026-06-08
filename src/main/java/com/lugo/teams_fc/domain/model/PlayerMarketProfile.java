package com.lugo.teams_fc.domain.model;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "player_market_profiles")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PlayerMarketProfile {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "player_id", nullable = false, unique = true)
    private Player player;

    @Builder.Default
    @Column(nullable = false)
    private boolean active = false;      // si el jugador se postuló activamente

    @Builder.Default
    @Column(nullable = false)
    private boolean visible = true;      // si oculta temporalmente su perfil

    @Column(length = 500)
    private String description;           // "Delantero rápido, juego fines de semana..."

    // Ubicación (para búsqueda)
    private String city;
    private String department;
    private String country;

    // Coordenadas (para distancia futura)
    private Double latitude;
    private Double longitude;

    // Radio máximo en km (0 = sin límite)
    private Integer maxDistanceKm;

    // Disponibilidad por fechas
    private LocalDate availableFrom;
    private LocalDate availableUntil;

    // Preferencias horarias
    private boolean weekendsAvailable;
    private boolean weekdaysAvailable;

    // Tipo de partidos que acepta
    private boolean acceptsFriendlyMatches;
    private boolean acceptsTournamentMatches;

    // Si acepta recibir invitaciones (convocatorias)
    private boolean acceptsInvitations;

    // Tipo de disponibilidad general
    @Enumerated(EnumType.STRING)
    private MarketAvailabilityType availabilityType;

    // Score futuro para ranking (por ahora null, calculable después)
    private Double marketScore;

    // Auditoría
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    @Builder.Default
    @Column(name = "fee", nullable = false)
    private Integer fee = 0;
}