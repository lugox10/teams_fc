package com.lugo.teams_fc.domain.model;

import jakarta.persistence.Embeddable;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Embeddable
@Getter
@NoArgsConstructor
@AllArgsConstructor
public class PersonalData {

    private String direccion;
    private int telefono;
    private String email;
    private String password;
    private String barrioResidencia;
    private int contactoEmergencia;
    private int edad;
    private String eps;
}
