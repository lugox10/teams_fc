package com.lugo.teams_fc.infrastructure.controller;

import com.lugo.teams_fc.application.dto.MatchDTO;
import com.lugo.teams_fc.application.dto.MatchDetalleDTO;
import com.lugo.teams_fc.application.dto.MatchResumenDTO;
import com.lugo.teams_fc.application.dto.ParticipationPlayerDTO;
import com.lugo.teams_fc.application.mapper.MatchMapper;
import com.lugo.teams_fc.application.mapper.ParticipationPlayerMapper;
import com.lugo.teams_fc.application.service.MatchService;
import com.lugo.teams_fc.domain.model.EstadoEncuentro;
import com.lugo.teams_fc.domain.model.Match;
import com.lugo.teams_fc.domain.model.ParticipationPlayer;
import com.lugo.teams_fc.domain.repositories.ParticipationPlayerRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.List;

@Tag(name = "Encuentros", description = "Operaciones relacionadas con partidos programados")
@RestController
@RequestMapping("/encuentros")
public class MatchController {

    private final MatchService matchService;
    private final ParticipationPlayerRepository participationRepo;

    public MatchController(MatchService matchService, ParticipationPlayerRepository participationRepo) {
        this.matchService = matchService;
        this.participationRepo = participationRepo;
    }

    @Operation(summary = "Ver encuentro actual o próximo", description = "Devuelve el encuentro de hoy o el más próximo en el futuro")
    @ApiResponse(responseCode = "200", description = "Encuentro encontrado")
    @ApiResponse(responseCode = "404", description = "No hay encuentros futuros")
    @GetMapping("/verEncuentroActual")
    public Match verEncuentroActual() {
        return matchService.obtenerEncuentroDeHoyOProximo()
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "No hay encuentros programados para hoy ni para fechas próximas"
                ));
    }

    @Operation(summary = "Crear nuevo encuentro", description = "Registra un nuevo partido con los datos suministrados")
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/crear-encuentro-futbolero")
    public Match crearNuevoEncuentro(@Valid @RequestBody MatchDTO dto) {
        return matchService.crearEncuentro(dto);
    }

    @Operation(
            summary = "Cerrar el encuentro actual",
            description = "Permite al administrador finalizar el partido actual sin necesidad de conocer su ID"
    )
    @ApiResponse(responseCode = "200", description = "Encuentro cerrado correctamente")
    @ApiResponse(responseCode = "404", description = "No hay encuentro pendiente para cerrar")
    @ApiResponse(responseCode = "409", description = "El encuentro ya está cerrado o cancelado")
    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/encuentroActual/cerrar")
    public MatchDetalleDTO cerrarEncuentroActual() {
        Match match = matchService.obtenerEncuentroDeHoyOProximo()
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "No hay encuentro pendiente para cerrar"));

        if (match.getEstado() != EstadoEncuentro.PENDIENTE) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "El encuentro ya está cerrado o cancelado");
        }

        match.setEstado(EstadoEncuentro.FINALIZADO);
        Match cerrado = matchService.guardarEncuentro(match);

        List<ParticipationPlayer> participaciones = participationRepo.findByEncuentroId(cerrado.getId());
        List<ParticipationPlayerDTO> jugadoresDTO = participaciones.stream()
                .map(ParticipationPlayerMapper::toDTO)
                .toList();

        return MatchMapper.toDetalleDTO(cerrado, jugadoresDTO);
    }

    @Operation(summary = "Listar todos los encuentros", description = "Devuelve todos los encuentros registrados")
    @ApiResponse(responseCode = "200", description = "Encuentros listados correctamente")
    @GetMapping
    public List<Match> listarTodosLosEncuentros() {
        return matchService.listarTodosLosEncuentros();
    }

    @GetMapping("/buscar/rangoDeFechasEncuentros")
    @Operation(summary = "Listar encuentros entre dos fechas")
    public List<MatchResumenDTO> listarPorRangoDeFecha(
            @RequestParam LocalDate desde,
            @RequestParam LocalDate hasta) {
        return matchService.obtenerEncuentrosEntreFechas(desde, hasta);
    }

    @GetMapping("/detalleDelEncuentro/{id}")
    @Operation(summary = "Detalle completo de un partido",
            description = "Devuelve todos los datos del partido y los jugadores confirmados")
    @ApiResponse(responseCode = "200", description = "Detalle encontrado")
    @ApiResponse(responseCode = "404", description = "Encuentro no encontrado")
    public MatchDetalleDTO detalleEncuentro(@PathVariable Long id) {
        return matchService.obtenerDetalleDelEncuentro (id);
    }

    @Operation(
            summary = "Actualizar el encuentro actual",
            description = "Permite al administrador modificar directamente el partido actual sin necesidad de especificar el ID"
    )
    @ApiResponse(responseCode = "200", description = "Encuentro actualizado correctamente")
    @ApiResponse(responseCode = "404", description = "No hay encuentro programado actualmente")
    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/actual/admin")
    public Match actualizarEncuentroActual(@Valid @RequestBody MatchDTO dto) {
        Match actual = matchService.obtenerEncuentroDeHoyOProximo()
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "No hay encuentro programado para hoy ni futuro cercano"));

        return matchService.actualizarEncuentro(actual.getId(), dto);
    }

    @Operation(summary = "Eliminar encuentro por ID", description = "Elimina un partido registrado en el sistema según su ID")
    @ApiResponse(responseCode = "204", description = "Encuentro eliminado exitosamente")
    @ApiResponse(responseCode = "404", description = "Encuentro no encontrado")
    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/eliminarRegistroEncuentro/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminarEncuentro(@PathVariable Long id) {
        matchService.eliminarEncuentro(id);
    }
}
