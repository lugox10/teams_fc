package com.lugo.teams_fc.domain.repositories;

import com.lugo.teams_fc.domain.model.Invitacion;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDateTime;
import java.util.Optional;

public interface InvitacionRepository extends JpaRepository<Invitacion, Long> {
    Optional<Invitacion> findByTokenAndUsadoFalse(String token);
    Optional<Invitacion> findByTokenAndUsadoFalseAndFechaExpiracionAfter(String token, LocalDateTime now);
    long countByEncuentroIdAndUsadoFalse(Long encuentroId);
    Optional<Invitacion> findByToken(String token);  // ← NUEVO

}