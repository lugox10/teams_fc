package com.lugo.teams_fc.application.mapper;

import com.lugo.teams_fc.application.dto.DTOsTeamsFC.PersonalDataDTO;
import com.lugo.teams_fc.domain.model.PersonalData;

public class PersonalDataMapper {


    public static PersonalData toEntity(PersonalDataDTO dto) {
        return PersonalData.builder()
                .direccion(dto.getDireccion())
                .telefono(dto.getTelefono())
                .email(dto.getEmail())
                .password(dto.getPassword())
                .barrioResidencia(dto.getBarrioResidencia())
                .telefonoEmergencia(dto.getTelefonoEmergencia())
                .edad(dto.getEdad())
                .eps(dto.getEps())
                .termsAccepted(dto.isTermsAccepted())
                .resetToken(dto.getResetToken())           // ← NUEVO
                .tokenExpiration(dto.getTokenExpiration()) // ← NUEVO
                .build();
    }


    public static PersonalDataDTO toDTO(PersonalData personalData) {
        PersonalDataDTO dto = new PersonalDataDTO();
        dto.setDireccion(personalData.getDireccion());
        dto.setTelefono(personalData.getTelefono());
        dto.setEmail(personalData.getEmail());
        dto.setPassword(personalData.getPassword());
        dto.setBarrioResidencia(personalData.getBarrioResidencia());
        dto.setTelefonoEmergencia(personalData.getTelefonoEmergencia());
        dto.setEdad(personalData.getEdad());
        dto.setEps(personalData.getEps());
        dto.setTermsAccepted(personalData.isTermsAccepted());
        dto.setTermsAcceptedAt(personalData.getTermsAcceptedAt());

        return dto;
    }
}
