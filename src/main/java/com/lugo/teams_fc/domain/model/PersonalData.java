package com.lugo.teams_fc.domain.model;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.*;

import java.time.LocalDateTime;



@Builder
@Embeddable
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class PersonalData {
    @Column(nullable = true)
    private String direccion;
    @Column(nullable = true)
    private String telefono;
    @Column(name = "email", unique = true, nullable = false)
    private String email;
    @Column(name = "personal_data_password", nullable = false)
    private String password;
    @Column(nullable = true)
    private String barrioResidencia;
    @Column(nullable = true)
    private String telefonoEmergencia;
    @Column(nullable = true)
    private int edad;
    @Column(nullable = true)
    private String eps;


    private boolean termsAccepted;

    @Column(nullable = true)
    private LocalDateTime termsAcceptedAt;

    private String resetToken;
    private LocalDateTime tokenExpiration;



}