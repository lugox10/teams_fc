package com.lugo.teams_fc.security;

import com.lugo.teams_fc.domain.repositories.PlayerRepository;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.*;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class    CustomUserDetailsService implements UserDetailsService {

    private final PlayerRepository playerRepository;

    public CustomUserDetailsService(PlayerRepository playerRepository) {
        this.playerRepository = playerRepository;
    }

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        var player = playerRepository.findAll().stream()
                .filter(p -> p.getUserName().equals(username))
                .findFirst()
                .orElseThrow(() -> new UsernameNotFoundException("Usuario no encontrado"));

        return new User(
                player.getUserName(),
                player.getPersonalData().getPassword(),
                List.of(new SimpleGrantedAuthority("ROLE_" + player.getRole().name()))
        );
    }
}
