package com.lugo.teams_fc.application.mapper;

import com.lugo.teams_fc.application.dto.PersonalDataDTO;
import com.lugo.teams_fc.domain.model.PersonalData;

public class PersonalDataMapper {

    public static PersonalData toEntity(PersonalDataDTO dto) {
        return new PersonalData(
                dto.direccion(),
                dto.telefono(),
                dto.email(),
                dto.password(),
                dto.barrioResidencia(),
                dto.telefonoEmergencia (),
                dto.edad(),
                dto.eps()
        );
    }

    public static PersonalDataDTO toDTO(PersonalData personalData) {
        return new PersonalDataDTO(
                personalData.getDireccion(),
                personalData.getTelefono(),
                personalData.getEmail(),
                personalData.getPassword(),
                personalData.getBarrioResidencia(),
                personalData.getContactoEmergencia(),
                personalData.getEdad(),
                personalData.getEps()
        );
    }
}
