package com.lugo.teams_fc.application.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.Getter;


    @Data
    public class MatchAdminViewDTO {
        private Long id;
        private String jornada;
        private String nombreEquipoA;
        private String nombreEquipoB;
    }


