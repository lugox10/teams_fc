package com.lugo.teams_fc;

import com.lugo.teams_fc.application.dto.SeeCurrentMeetingDTO;
import com.lugo.teams_fc.application.service.serviceImpl.MatchServiceImpl;
import com.lugo.teams_fc.domain.model.EstadoEncuentro;
import com.lugo.teams_fc.domain.model.Match;
import com.lugo.teams_fc.domain.repositories.MatchRepository;
import com.lugo.teams_fc.domain.repositories.ParticipationPlayerRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MatchServiceImplTest {

    @Mock
    private MatchRepository matchRepo;

    @Mock
    private ParticipationPlayerRepository participationRepo;

    @InjectMocks
    private MatchServiceImpl matchService;

    @Test
    void verEncuentroActual_CuandoNoHayEncuentro_RetornaDtoVacio() {
        // Configura mock
        when(matchRepo.findByEstado(EstadoEncuentro.ACTUAL)).thenReturn(Optional.empty());

        // Ejecuta método
        SeeCurrentMeetingDTO result = matchService.verEncuentroActual();

        // Verifica
        assertTrue(result.isSinEncuentro());
    }

    @Test
    void verEncuentroActual_CuandoHayEncuentro_RetornaDtoCompleto() {
        // Configura mocks
        Match mockMatch = new Match();
        mockMatch.setId(1L);
        when(matchRepo.findByEstado(EstadoEncuentro.ACTUAL)).thenReturn(Optional.of(mockMatch));
        when(participationRepo.findByEncuentroIdAndCanceladaFalse(anyLong())).thenReturn(List.of());

        // Ejecuta
        SeeCurrentMeetingDTO result = matchService.verEncuentroActual();

        // Verifica
        assertFalse(result.isSinEncuentro());
        assertEquals(1L, result.getId());  // Corregido: se verifica el ID, no sinEncuentro
    }
}