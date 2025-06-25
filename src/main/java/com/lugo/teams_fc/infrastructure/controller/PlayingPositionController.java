package com.lugo.teams_fc.infrastructure.controller;

import com.lugo.teams_fc.domain.model.PlayingPosition;
import org.springframework.web.bind.annotation.*;

import java.util.Arrays;
import java.util.List;

@RestController
@RequestMapping("/api/posiciones")
public class PlayingPositionController {

    @GetMapping//funciona ok
    public List<String> listarPosiciones() {
        return Arrays.stream(PlayingPosition.values())
                .map(Enum::name) // Si preferís mostrar en minúsculas: .map(p -> p.name().toLowerCase())
                .toList();
    }

}
