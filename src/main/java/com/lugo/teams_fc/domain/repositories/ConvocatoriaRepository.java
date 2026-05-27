package com.lugo.teams_fc.domain.repositories;

import com.lugo.teams_fc.domain.model.Convocatoria;
import com.lugo.teams_fc.domain.model.EstadoConvocatoria;
import com.lugo.teams_fc.domain.model.ParticipationPlayer;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface ConvocatoriaRepository extends JpaRepository<Convocatoria, Long> {
    @Query("SELECT c FROM Convocatoria c " +
            "JOIN FETCH c.jugador " +
            "JOIN FETCH c.liga " +
            "LEFT JOIN FETCH c.encuentro " +
            "WHERE c.token = :token")
    Optional<Convocatoria> findByToken(@Param("token") String token);
    List<Convocatoria> findByJugadorIdAndEstado(Long jugadorId, EstadoConvocatoria estado);
    List<Convocatoria> findByLigaIdAndEstado(Long ligaId, EstadoConvocatoria estado);

    @Query("SELECT c FROM Convocatoria c WHERE c.estado = :estado AND c.fechaExpiracion < :now")
    List<Convocatoria> findExpiredByEstado(@Param("estado") EstadoConvocatoria estado, @Param("now") LocalDateTime now);

    boolean existsByJugadorIdAndEncuentroIdAndEstado(Long jugadorId, Long encuentroId, EstadoConvocatoria estado);

}