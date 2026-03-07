package com.lugo.teams_fc.domain.model;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Límites por plan:
 * - maxPlayers: máximo de jugadores activos (-1 = ilimitado)
 * - matchesIncluded: matches incluidos al asignar el plan (-1 = ilimitado)
 * - accumulatesOnUpgrade: si al hacer upgrade suma matches al disponible o lo reemplaza
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class PlanLimits {
    private int maxPlayers;
    private int matchesIncluded;
    private boolean accumulatesOnUpgrade;

    private boolean privateLeaguesAllowed;
    // otros límites
}