package com.lugo.teams_fc.security;

import com.lugo.teams_fc.domain.model.Player;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.*;

public class UserDetailsImpl implements UserDetails {

    private final Player player;

    public UserDetailsImpl(Player player) {
        this.player = player;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority("ROLE_" + player.getRole().name()));
    }

    @Override public String getPassword() { return player.getPersonalData().getPassword(); }
    @Override public String getUsername() { return player.getUserName(); }
    @Override public boolean isAccountNonExpired() { return true; }
    @Override public boolean isAccountNonLocked() { return true; }
    @Override public boolean isCredentialsNonExpired() { return true; }
    @Override public boolean isEnabled() { return true; }

    public Player getPlayer() {
        return player;
    }
}
