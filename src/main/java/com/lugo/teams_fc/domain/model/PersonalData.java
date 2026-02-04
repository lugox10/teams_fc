package com.lugo.teams_fc.domain.model;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Embeddable
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class PersonalData {

    private String direccion;
    private String telefono;
    @Column (name = "email", unique = true, nullable = false)
    private String email;
    @Column(name = "personal_data_password", nullable = false)
    private String password;
    private String barrioResidencia;
    private String telefonoEmergencia;
    private int edad;
    private String eps;
   @Column(nullable = false)
   private boolean termsAccepted;

    @Column(nullable = true)
   private LocalDateTime termsAcceptedAt;

}
