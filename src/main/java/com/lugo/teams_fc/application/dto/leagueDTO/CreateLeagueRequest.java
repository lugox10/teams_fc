package com.lugo.teams_fc.application.dto.leagueDTO;

import jakarta.validation.constraints.*;
import lombok.Data;
import org.springframework.web.multipart.MultipartFile;

@Data
public class CreateLeagueRequest {

    @NotBlank(message = "El nombre de la liga es obligatorio")
    @Size(min = 3, max = 50, message = "El nombre debe tener entre 3 y 50 caracteres")
    private String name;

    @NotNull(message = "Debes proporcionar un logo para la liga")
    private MultipartFile logo;


    private Integer maxPlayers; // opcional, se usará 60 por defecto
}