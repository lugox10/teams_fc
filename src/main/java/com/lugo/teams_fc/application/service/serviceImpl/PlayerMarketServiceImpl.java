package com.lugo.teams_fc.application.service.serviceImpl;

import com.lugo.teams_fc.application.dto.PlayerMarketCardDTO;
import com.lugo.teams_fc.application.dto.PlayerMarketFilterDTO;
import com.lugo.teams_fc.application.dto.PlayerMarketProfileDTO;
import com.lugo.teams_fc.application.mapper.PlayerMarketMapper;
import com.lugo.teams_fc.application.service.services.PlayerMarketService;
import com.lugo.teams_fc.domain.model.Player;
import com.lugo.teams_fc.domain.model.PlayerMarketProfile;
import com.lugo.teams_fc.domain.model.PlayerStats;
import com.lugo.teams_fc.domain.repositories.PlayerMarketProfileRepository;
import com.lugo.teams_fc.domain.repositories.PlayerRepository;
import com.lugo.teams_fc.domain.repositories.PlayerStatsRepository;
import com.lugo.teams_fc.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class PlayerMarketServiceImpl implements PlayerMarketService {

    private final PlayerMarketProfileRepository profileRepository;
    private final PlayerRepository playerRepository;
    private final PlayerStatsRepository statsRepository;
    private final PlayerMarketMapper mapper;

    @Override
    @Transactional(readOnly = true)
    public PlayerMarketProfileDTO getProfileByPlayerId(Long playerId) {
        return profileRepository.findByPlayerId(playerId)
                .map(mapper::toProfileDTO)
                .orElse(null);
    }

    @Override
    @Transactional
    public PlayerMarketProfileDTO createOrUpdateProfile(PlayerMarketProfileDTO dto) {
        Long currentPlayerId = SecurityUtils.getCurrentPlayerId();
        if (currentPlayerId == null) {
            throw new RuntimeException("Usuario no autenticado");
        }

        Player player = playerRepository.findById(currentPlayerId)
                .orElseThrow(() -> new RuntimeException("Player not found"));

        PlayerMarketProfile profile = profileRepository.findByPlayerId(currentPlayerId)
                .orElse(PlayerMarketProfile.builder()
                        .player(player)
                        .build());

        profile.setActive(dto.isActive());
        profile.setVisible(dto.isVisible());
        profile.setDescription(dto.getDescription());
        profile.setCity(dto.getCity());
        profile.setDepartment(dto.getDepartment());
        profile.setCountry(dto.getCountry());
        profile.setLatitude(dto.getLatitude());
        profile.setLongitude(dto.getLongitude());
        profile.setMaxDistanceKm(dto.getMaxDistanceKm());
        profile.setAvailableFrom(dto.getAvailableFrom());
        profile.setAvailableUntil(dto.getAvailableUntil());
        profile.setWeekendsAvailable(dto.isWeekendsAvailable());
        profile.setWeekdaysAvailable(dto.isWeekdaysAvailable());
        profile.setAcceptsFriendlyMatches(dto.isAcceptsFriendlyMatches());
        profile.setAcceptsTournamentMatches(dto.isAcceptsTournamentMatches());
        profile.setAcceptsInvitations(dto.isAcceptsInvitations());
        profile.setAvailabilityType(dto.getAvailabilityType());
        profile.setFee(dto.getFee());
        dto.setEmail(player.getPersonalData().getEmail());

        if (profile.getCreatedAt() == null) {
            profile.setCreatedAt(LocalDateTime.now());
        }
        profile.setUpdatedAt(LocalDateTime.now());

        PlayerMarketProfile saved = profileRepository.save(profile);
        return mapper.toProfileDTO(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public List<PlayerMarketCardDTO> searchPlayers(PlayerMarketFilterDTO filter) {
        PlayerMarketFilterDTO safeFilter = (filter != null) ? filter : new PlayerMarketFilterDTO();
        sanitizeFilter(safeFilter);  // ← debe ejecutarse

        List<PlayerMarketProfile> profiles = profileRepository.findAvailableProfiles(
                normalize(safeFilter.getQuery()),
                normalize(safeFilter.getCity()),
                normalize(safeFilter.getDepartment()),
                normalize(safeFilter.getCountry()),
                safeFilter.getPosition(),
                safeFilter.getWeekendsAvailable(),
                safeFilter.getWeekdaysAvailable(),
                safeFilter.getAcceptsFriendlyMatches(),
                safeFilter.getAcceptsTournamentMatches()
        );

        if (profiles == null || profiles.isEmpty()) {
            return Collections.emptyList();
        }

        return profiles.stream()
                .map(profile -> buildCard(profile, safeFilter))
                .filter(Objects::nonNull)
                .sorted(getComparator(safeFilter.getSortBy()))
                .collect(Collectors.toList());
    }

    private Comparator<PlayerMarketCardDTO> getComparator(String sortBy) {
        if (sortBy == null) {
            return Comparator.comparing(PlayerMarketCardDTO::getMarketScore, Comparator.nullsLast(Double::compareTo)).reversed();
        }
        switch (sortBy) {
            case "goals":
                return Comparator.comparingInt(PlayerMarketCardDTO::getTotalGoals).reversed();
            case "assists":
                return Comparator.comparingInt(PlayerMarketCardDTO::getTotalAssists).reversed();
            case "participations":
                return Comparator.comparingInt(PlayerMarketCardDTO::getTotalParticipations).reversed();
            case "recent":
                return Comparator.comparing(PlayerMarketCardDTO::getPlayerId, Comparator.nullsLast(Long::compareTo)).reversed();
            default:
                return Comparator.comparing(PlayerMarketCardDTO::getMarketScore, Comparator.nullsLast(Double::compareTo)).reversed();
        }
    }

    private PlayerMarketCardDTO buildCard(PlayerMarketProfile profile, PlayerMarketFilterDTO filter) {
        if (profile == null || profile.getPlayer() == null) {
            return null;
        }

        Player player = profile.getPlayer();
        PlayerStats stats = statsRepository.findByJugadorId(player.getId()).orElse(null);

        int totalGoals = stats != null ? stats.getTotalGoles() : 0;
        int totalAssists = stats != null ? stats.getTotalAsistencias() : 0;
        int totalParticipations = stats != null ? stats.getTotalParticipaciones() : 0;
        int age = player.getPersonalData() != null ? player.getPersonalData().getEdad() : 0;

        if (filter.getMinGoals() != null && totalGoals < filter.getMinGoals()) return null;
        if (filter.getMinAssists() != null && totalAssists < filter.getMinAssists()) return null;
        if (filter.getMinParticipations() != null && totalParticipations < filter.getMinParticipations()) return null;

        if (Boolean.TRUE.equals(filter.getAvailableOnly()) && !(profile.isActive() && profile.isVisible())) return null;
        if (Boolean.TRUE.equals(filter.getActiveOnly()) && !profile.isActive()) return null;

        return mapper.toCardDTO(profile, totalGoals, totalAssists, totalParticipations, age);
    }

    private String normalize(String value) {
        return (value == null || value.isBlank()) ? null : value.trim();
    }
    private void sanitizeFilter(PlayerMarketFilterDTO filter) {
        if (filter.getWeekendsAvailable() != null && !filter.getWeekendsAvailable()) filter.setWeekendsAvailable(null);
        if (filter.getWeekdaysAvailable() != null && !filter.getWeekdaysAvailable()) filter.setWeekdaysAvailable(null);
        if (filter.getAcceptsFriendlyMatches() != null && !filter.getAcceptsFriendlyMatches()) filter.setAcceptsFriendlyMatches(null);
        if (filter.getAcceptsTournamentMatches() != null && !filter.getAcceptsTournamentMatches()) filter.setAcceptsTournamentMatches(null);
        if (filter.getAvailableOnly() != null && !filter.getAvailableOnly()) filter.setAvailableOnly(null);
        if (filter.getActiveOnly() != null && !filter.getActiveOnly()) filter.setActiveOnly(null);
    }
}