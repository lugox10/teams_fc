package com.lugo.teams_fc.application.mapper;

import com.lugo.teams_fc.application.dto.PersonalDataDTO;
import com.lugo.teams_fc.domain.model.PersonalData;

public class PersonalDataMapper {

    public static PersonalData toEntity(PersonalDataDTO dto) {
        return new PersonalData(
                dto.getDireccion(),
                dto.getTelefono(),
                dto.getEmail(),
                dto.getPassword(),
                dto.getBarrioResidencia(),
                dto.getTelefonoEmergencia(),
                dto.getEdad(),
                dto.getEps(),
                dto.isTermsAccepted(),
                dto.getTermsAcceptedAt()


        );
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
