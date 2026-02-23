    package com.lugo.teams_fc.application.dto.DTOsTeamsFC;

    import io.swagger.v3.oas.annotations.media.Schema;
    import lombok.*;
    import java.util.List;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    @Schema(description = "Estadísticas completas del jugador")
    public class PlayerStatsDTO {

        private Long id;

        @Schema(description = "Username del jugador")
        private String userName;
        private Long leagueId;

        private int totalParticipaciones;
        private int totalGoles;
        private int totalAsistencias;
        private int vecesComoArquero;
        private int partidosGanados;
        private int partidosEmpatados;
        private int partidosPerdidos;


        @Schema(description = "Cantidad de cancelaciones de asistencia")
        private int totalCancelaciones;

        private String photo; // ruta/archivo de la foto
        @Schema(description = "Jugador asociado a estas estadísticas")
        private PlayerDTO jugador;

        // ---------- posición principal y % (ahora String e int para coincidir con impl) ----------
        @Schema(description = "Posición más frecuente (nombre)")
        private String posicionPrincipal;

        @Schema(description = "Porcentaje de la posición principal (entero)")
        private int porcentajePosicionPrincipal;

        // ---------- métricas y promedios ----------
        @Schema(description = "Promedio de asistencia del jugador (en %)")
        private double porcentajeAsistencia;

        private double porcentajeCompromiso;

        private double porcentajeGoles;

        @Schema(description = "Promedio global de goles por jugador")
        private double promedioGlobalGoles;

        @Schema(description = "Promedio global de asistencias por jugador")
        private double promedioGlobalAsistencias;

        // ---------- mensajes / retroalimentación ----------
        @Schema(description = "Frase de retroalimentación sobre goles recientes")
        private String mensajeRachaGoles;

        @Schema(description = "Frase de retroalimentación sobre asistencias recientes")
        private String mensajeRachaAsistencias;

        private String mensajeCompromiso;

        // ---------- últimos 5 encuentros (para gráfico) ----------
        @Schema(description = "Goles en los últimos 5 encuentros (orden: más recientes primero, rellenado con 0 si faltan)")
        private List<Integer> last5Goles;

        @Schema(description = "Asistencias en los últimos 5 encuentros (orden: más recientes primero)")
        private List<Integer> last5Asistencias;

        @Schema(description = "Labels (fechas) para los últimos 5 encuentros")
        private List<String> last5Labels;

        // ---------- top 3 posiciones y sus conteos (para gráfico) ----------
        @Schema(description = "Top 3 posiciones más frecuentes (nombres)")
        private List<String> topPositions;

        @Schema(description = "Conteo de veces para cada posición en topPositions (misma orden)")
        private List<Long> topPositionsCounts;

        // ---------- resumen recientes (conteos simples) ----------
        @Schema(description = "Cantidad de partidos recientes en los que hizo gol")
        private int partidosRecientesConGol;

        @Schema(description = "Cantidad de partidos recientes sin gol")
        private int partidosRecientesSinGoles;

        @Schema(description = "Cantidad de partidos recientes en los que dio asistencia")
        private int partidosRecientesConAsistencia;

        @Schema(description = "Cantidad de partidos recientes sin asistencia")
        private int partidosRecientesSinAsistencias;

        // participación actual / próxima
        @Schema(description = "Estado de participación del jugador en el próximo encuentro")
        private ParticipationStatusDTO participationStatus;

        @Schema(description = "Cantidad de partidos donde marcó al menos un gol")
        private int partidosConGol;

        @Schema(description = "Cantidad de partidos donde dio al menos una asistencia")
        private int partidosConAsistencia;

        private int indiceOfensivo;
        private int nivelForma;        // 0 baja | 1 media | 2 alta
        private String labelForma;     // "FORMA BAJA", "FORMA IRREGULAR", "FORMA ALTA"
        private int barraForma;        // 0–100
        private String descripcionForma;

        private int impactoEquipo;      // 0–100
        private int winRate;            // %
        private int golRate;            // %
        private int asistenciaRate;     // %
        private int drawRate;          // % de empates sobre partidos totales
        private int participacionRate; // % de asistencia sobre partidos totales
        // % de asistencia sobre partidos totales



        // ---------- KPIs de arquero ----------

        private double porcentajeComoArquero;          // % de partidos jugados como arquero sobre total
        private double promedioGolesRecibidos;        // promedio de goles recibidos por partido como arquero
        private int impactoArquero;                    // KPI final positivo basado en victorias/empates/participación/goles recibidos
        private int winRateArquero;                    // % victorias jugando como arquero
        private int drawRateArquero;                   // % empates jugando como arquero
        private int loseRateArquero;

        // % derrotas jugando como arquero

        // ================= MÉTRICAS DERIVADAS (UI READY) =================

        @Schema(description = "Efectividad de gol (% por participación)")
        public double getEfectividadGol() {
            if (totalParticipaciones <= 0 || totalGoles <= 0) return 0.0;
            return round1((totalGoles * 10.0) / totalParticipaciones);
        }

        @Schema(description = "Efectividad de asistencia (% por participación)")
        public double getEfectividadAsistencia() {
            if (totalParticipaciones <= 0 || totalAsistencias <= 0) return 0.0;
            return round1((totalAsistencias * 10.0) / totalParticipaciones);
        }

        @Schema(description = "Promedio de goles por partido")
        public double getPromedioGolesPorPartido() {
            if (totalParticipaciones <= 0 || totalGoles <= 0) return 0.0;
            return round1((double) totalGoles / totalParticipaciones);
        }

        @Schema(description = "Promedio de asistencias por partido")
        public double getPromedioAsistenciasPorPartido() {
            if (totalParticipaciones <= 0 || totalAsistencias <= 0) return 0.0;
            return round1((double) totalAsistencias / totalParticipaciones);
        }

        @Schema(description = "Porcentaje de partidos con gol")
        public double getPorcentajePartidosConGol() {
            if (totalParticipaciones <= 0 || partidosConGol <= 0) return 0.0;
            return round1((partidosConGol * 100.0) / totalParticipaciones);
        }


        @Schema(description = "Porcentaje de partidos con asistencia")
        public double getPorcentajePartidosConAsistencia() {
            if (totalParticipaciones <= 0 || partidosConAsistencia <= 0) return 0.0;
            return round1((partidosConAsistencia * 100.0) / totalParticipaciones);
        }


        @Schema(description = "Porcentaje de partidos con impacto ofensivo (gol o asistencia)")
        public double getPorcentajePartidosConImpacto() {
            if (totalParticipaciones <= 0) return 0.0;

            int partidosConImpacto = Math.min(
                    totalParticipaciones,
                    partidosConGol + partidosConAsistencia
            );

            return round1((partidosConImpacto * 100.0) / totalParticipaciones);
        }


        // helper privado del DTO
        private double round1(double v) {
            return Math.round(v * 10d) / 10d;
        }


        // ===== NIVEL DE FORMA (0–2) =====
        public int getNivelForma() {
            int impacto = partidosRecientesConGol + partidosRecientesConAsistencia;

            if (impacto >= 3)
                return 2; // alta
            if (impacto >= 2)
                return 1; // media
            return 0;                   // baja
        }

        public String getLabelForma() {
            return switch (getNivelForma()) {
                case 2 -> "Forma alta";
                case 1 -> "Forma irregular";
                default -> "Forma baja";
            };
        }

        // porcentaje simple para barra (0–100)
        public int getBarraForma() {
            return switch (getNivelForma()) {
                case 2 -> 90;
                case 1 -> 55;
                default -> 25;
            };


        }





    }
