package com.lugo.teams_fc.domain.model;

public enum PlayingPosition {
    ARQUERO,
    DEFENSA,
    VOLANTE,
    MEDIOCAMPISTA,
    DELANTERO,
    THE_BEST_PLAYER;

    public static PlayingPosition fromStringFlexible(String value) {
        for (PlayingPosition pos : PlayingPosition.values()) {
            if (pos.name().equalsIgnoreCase(value.trim())) {
                return pos;
            }
        }
        throw new IllegalArgumentException("Posición inválida: " + value);
    }

    public String toUpperCase() {
        return this.name().toUpperCase();
    }
}


