package com.lugo.teams_fc.domain.model;

public enum MatchFormat {
    F5V5("5 vs 5", 5),
    F6V6("6 vs 6", 6),
    F7V7("7 vs 7", 7),
    F8V8("8 vs 8", 8),
    F9V9("9 vs 9", 9),
    F10V10("10 vs 10", 10),
    F11V11("11 vs 11", 11);

    private final String displayName;
    private final int playersPerTeam;

    MatchFormat(String displayName, int playersPerTeam) {
        this.displayName = displayName;
        this.playersPerTeam = playersPerTeam;
    }

    public String getDisplayName() {
        return displayName;
    }

    public int getPlayersPerTeam() {
        return playersPerTeam;
    }

    public int getTotalPlayers() {
        return playersPerTeam * 2;
    }

    // Método auxiliar para obtener el formato a partir del número (opcional)
    public static MatchFormat fromPlayersPerTeam(int players) {
        for (MatchFormat format : values()) {
            if (format.playersPerTeam == players) return format;
        }
        throw new IllegalArgumentException("Formato no soportado: " + players);
    }
}