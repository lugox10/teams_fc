
    package com.lugo.teams_fc.application.dto;

    import lombok.*;
    import org.springframework.web.multipart.MultipartFile;

    import java.time.LocalDate;
    import java.time.LocalTime;
    import java.util.List;

    @Getter
    @Setter
    @AllArgsConstructor
    @NoArgsConstructor
    @Builder
    public class SeeCurrentMeetingDTO {
        private Long id;
        private String jornada;
        private LocalDate fecha;
        private String ubicacion;
        private LocalTime horaInicio;
        private int duracion;
        private String tipoDeCancha;
        private List<EquipoDTO> equipos;
        private String fotoCancha;
        @Builder.Default
        private boolean sinEncuentro = false;
        private String observaciones;




        @Data
        public static class EquipoDTO {
            private String nombre;
            private List<JugadorDTO> jugadores;
            private int golesMarcados;
            private int asistencias;
            private String observacionesTeam;
        }

        @Data
        public static class JugadorDTO {
            private String username;
            private String posicion;
            private int golesMarcados;
            private int asistencias;
        }
    }