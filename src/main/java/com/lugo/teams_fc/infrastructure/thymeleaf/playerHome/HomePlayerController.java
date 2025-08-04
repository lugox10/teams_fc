package com.lugo.teams_fc.infrastructure.thymeleaf.playerHome;

import com.lugo.teams_fc.application.dto.*;
import com.lugo.teams_fc.application.service.MatchService;
import com.lugo.teams_fc.application.service.ParticipationService;
import com.lugo.teams_fc.application.service.PlayerService;
import com.lugo.teams_fc.application.service.PlayerStatsService;
import com.lugo.teams_fc.application.service.serviceImpl.PlayerServiceImpl;
import com.lugo.teams_fc.domain.model.Match;
import com.lugo.teams_fc.security.UserDetailsImpl;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.Collections;
import java.util.List;
import java.util.Optional;

@Controller
@RequestMapping("/web/player")
public class HomePlayerController {

    private final PlayerServiceImpl playerServiceImpl;
    private final PlayerService playerService;
    private final PlayerStatsService statsService;
    private final MatchService matchService;
    private final ParticipationService participationService;

    public HomePlayerController(PlayerServiceImpl playerServiceImpl, PlayerService playerService, PlayerStatsService statsService,
                                MatchService matchService, ParticipationService participationService) {
        this.playerServiceImpl = playerServiceImpl;
        this.playerService = playerService;
        this.statsService = statsService;
        this.matchService = matchService;
        this.participationService = participationService;
    }


    @GetMapping("/home")
    public String homePlayer(@AuthenticationPrincipal UserDetailsImpl user, Model model) {
        model.addAttribute("username", user.getUsername());
        model.addAttribute("rol", "JUGADOR");
        model.addAttribute("player", playerService.findByUsername(user.getUsername()));

        Optional<Match> optionalMatch = matchService.verEncuentroSegunCrud();

        if (optionalMatch.isPresent()) {
            Match match = optionalMatch.get();
            model.addAttribute("match", match);

            // Jugadores confirmados
            List<JugadorParaRegistroDTO> jugadoresConfirmados = matchService.listarConfirmadosDelEncuentroActual();
            model.addAttribute("jugadoresConfirmados", jugadoresConfirmados);

            // Posiciones disponibles (✅ REUTILIZADO)
            List<PositionDisponibilidadDTO> posicionesDisponibles = participationService.obtenerPosicionesDisponiblesDelEncuentroActual();
            model.addAttribute("posicionesDisponibles", posicionesDisponibles);

            // Totales pre-cálculo
            int totalCupos = posicionesDisponibles.stream().mapToInt(PositionDisponibilidadDTO::getTotal).sum();
            int totalOcupados = posicionesDisponibles.stream().mapToInt(PositionDisponibilidadDTO::getOcupados).sum();

            model.addAttribute("totalCupos", totalCupos);
            model.addAttribute("totalOcupados", totalOcupados);

            // 👇 Acá viene tu bloque mágico del "semáforo"
            int porcentajeOcupados = totalCupos > 0 ? (int) ((totalOcupados * 100.0) / totalCupos) : 0;

            String ocupacionNivel;
            if (porcentajeOcupados < 50) {
                ocupacionNivel = "success"; // 🟢
            } else if (porcentajeOcupados < 80) {
                ocupacionNivel = "warning"; // 🟡
            } else {
                ocupacionNivel = "danger"; // 🔴
            }

            model.addAttribute("ocupacionNivel", ocupacionNivel);

        } else {
            model.addAttribute("match", null);
            model.addAttribute("jugadoresConfirmados", Collections.emptyList());
            model.addAttribute("posicionesDisponibles", Collections.emptyList());
            model.addAttribute("totalCupos", 0);
            model.addAttribute("totalOcupados", 0);
            model.addAttribute("ocupacionNivel", "secondary"); // ⚫ por si no hay match
        }

        return "player/home-player";
    }




    @PostMapping("/actualizarFoto")
    public String actualizarFotoWeb(
            @RequestParam("file") MultipartFile archivo,
            @AuthenticationPrincipal UserDetails userDetails,
            RedirectAttributes redirectAttributes) {

        try {
            playerServiceImpl.guardarFotoJugador(userDetails.getUsername(), archivo); // ✔️ método correcto
            redirectAttributes.addFlashAttribute("success", "Foto actualizada correctamente");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Error al subir la foto: " + e.getMessage());
        }

        return "redirect:/web/player/perfil";
    }


    @GetMapping("/perfil")
    public String perfilPlayer(@AuthenticationPrincipal UserDetailsImpl user, Model model) {
        PlayerDTO player = playerService.findByUsername(user.getUsername());

        // 🔒 Evita NullPointer en la vista Thymeleaf si no hay datos personales aún
        if (player.getPersonalData() == null) {
            player.setPersonalData(new PersonalDataDTO());
        }

        model.addAttribute("player", player);

        try {
            model.addAttribute("stats", statsService.obtenerStatsPorUsername(user.getUsername()));
        } catch (Exception e) {
            model.addAttribute("stats", new PlayerStatsDTO());
        }

        return "player/perfil";
    }



    @PostMapping("/actualizar")
    public String actualizarPerfilDesdeWeb(
            @ModelAttribute("jugador") @Valid PlayerEditProfileDTO dto,
            BindingResult result,
            @RequestParam("nuevaFoto") MultipartFile nuevaFoto,
            Model model,
            @AuthenticationPrincipal UserDetails userDetails,
            RedirectAttributes redirectAttributes) {

        if (result.hasErrors()) {
            model.addAttribute("error", "Revisa los campos del formulario");
            return "player/editarPerfil";
        }

        try {
            playerServiceImpl.actualizarPerfilCompleto(userDetails.getUsername(), dto, nuevaFoto);
            redirectAttributes.addFlashAttribute("success", "Perfil actualizado correctamente");
        } catch (Exception e) {
            model.addAttribute("error", "Ocurrió un error: " + e.getMessage());
            return "player/editarPerfil";
        }

        return "redirect:/web/player/perfil";
    }


    @GetMapping("/perfil/editar")
    public String mostrarFormularioEdicion(@AuthenticationPrincipal UserDetailsImpl user, Model model) {
        PlayerDTO player = playerService.findByUsername(user.getUsername());
        PlayerEditProfileDTO dto = playerServiceImpl.mapearAEditProfile(player);
        model.addAttribute("jugador", dto);
        return "/player/editarPerfil"; // asegúrate de tener esta vista HTML en templates/web/player/
    }

    @GetMapping("/stats")
    public String statsPlayer(@AuthenticationPrincipal UserDetailsImpl user, Model model) {
        PlayerStatsDTO statsDto;
        try {
            statsDto = statsService.obtenerStatsPorUsername(user.getUsername());
        } catch (IllegalStateException e) {
            statsDto = new PlayerStatsDTO();
            statsDto.setUserName(user.getUsername());
        }
        model.addAttribute("stats", statsDto);
        return "player/player-stats";
    }

}
