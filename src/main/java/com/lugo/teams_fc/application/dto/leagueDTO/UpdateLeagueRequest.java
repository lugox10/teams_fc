package com.lugo.teams_fc.application.dto.leagueDTO;

import com.lugo.teams_fc.domain.model.LeagueVisibility;
import jakarta.validation.constraints.*;
import lombok.Data;
import org.springframework.web.multipart.MultipartFile;

@Data
public class UpdateLeagueRequest {
    @NotBlank(message = "El nombre es obligatorio")
    @Size(min = 3, max = 50, message = "El nombre debe tener entre 3 y 50 caracteres")
    private String name;

    @Min(1)
    @Max(1000)
    private Integer maxPlayers;

    private MultipartFile logo; // opcional, para nuevo logo

    private LeagueVisibility visibility;
}