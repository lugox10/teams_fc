package com.lugo.teams_fc.security;

import com.lugo.teams_fc.domain.model.Player;
import com.lugo.teams_fc.domain.repositories.PlayerRepository;
import org.springframework.security.core.userdetails.*;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
public class UserDetailsServiceImpl implements UserDetailsService {

    private final PlayerRepository playerRepository;

    public UserDetailsServiceImpl(PlayerRepository playerRepository) {
        this.playerRepository = playerRepository;
    }

    @Override
    public UserDetails loadUserByUsername(String login) throws UsernameNotFoundException {
        if (login == null || login.isBlank()) {
            throw new UsernameNotFoundException("Login vacío");
        }

        String valor = login.trim();

        // Si parece email, prueba email primero (optimización). Si no, prueba username primero.
        Optional<Player> maybePlayer = valor.contains("@")
                ? playerRepository.findByPersonalData_EmailIgnoreCase(valor)
                : playerRepository.findByUserNameIgnoreCase(valor);

        // Si no se encontró con la primera estrategia, intenta la otra.
        if (maybePlayer.isEmpty()) {
            maybePlayer = valor.contains("@")
                    ? playerRepository.findByUserNameIgnoreCase(valor)
                    : playerRepository.findByPersonalData_EmailIgnoreCase(valor);
        }

        Player player = maybePlayer
                .orElseThrow(() -> new UsernameNotFoundException("Jugador no encontrado: " + valor));

        return new UserDetailsImpl(player);
    }
}
