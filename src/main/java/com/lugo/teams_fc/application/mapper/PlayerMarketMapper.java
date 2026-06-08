package com.lugo.teams_fc.application.mapper;

import com.lugo.teams_fc.application.dto.PlayerMarketCardDTO;
import com.lugo.teams_fc.application.dto.PlayerMarketProfileDTO;
import com.lugo.teams_fc.domain.model.Player;
import com.lugo.teams_fc.domain.model.PlayerMarketProfile;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

@Mapper(componentModel = "spring")
public interface PlayerMarketMapper {

    @Mapping(target = "playerId", ignore = true)
    @Mapping(target = "email", ignore = true)
    PlayerMarketProfileDTO toProfileDTO(PlayerMarketProfile profile);

    @Mapping(source = "profile.player.id", target = "playerId")   // <-- AGREGA ESTA LÍNEA
    @Mapping(source = "profile.player.userName", target = "username")
    @Mapping(target = "fullName", expression = "java(buildFullName(profile.getPlayer()))")
    @Mapping(source = "profile.player.photo", target = "photo")
    @Mapping(source = "profile.city", target = "city")
    @Mapping(source = "profile.department", target = "department")
    @Mapping(source = "profile.country", target = "country")
    @Mapping(source = "profile.player.playingPosition", target = "mainPosition")
    @Mapping(source = "goals", target = "totalGoals")
    @Mapping(source = "assists", target = "totalAssists")
    @Mapping(source = "participations", target = "totalParticipations")
    @Mapping(source = "age", target = "age")
    @Mapping(source = "profile.marketScore", target = "marketScore")
    @Mapping(target = "available", expression = "java(isAvailable(profile))")
    @Mapping(source = "profile.description", target = "description")
    @Mapping(source = "profile.weekendsAvailable", target = "weekendsAvailable")
    @Mapping(source = "profile.weekdaysAvailable", target = "weekdaysAvailable")
    @Mapping(source = "profile.acceptsFriendlyMatches", target = "acceptsFriendlyMatches")
    @Mapping(source = "profile.acceptsTournamentMatches", target = "acceptsTournamentMatches")
    @Mapping(source = "profile.availableFrom", target = "availableFrom")
    @Mapping(source = "profile.availableUntil", target = "availableUntil")
    @Mapping(source = "profile.fee", target = "fee")
    @Mapping(target = "email", expression = "java(profile.getPlayer().getPersonalData().getEmail())")
    PlayerMarketCardDTO toCardDTO(PlayerMarketProfile profile,
                                  int goals,
                                  int assists,
                                  int participations,
                                  int age);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "player", ignore = true)
    @Mapping(target = "marketScore", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    void updateEntityFromDTO(PlayerMarketProfileDTO dto, @MappingTarget PlayerMarketProfile profile);

    default String buildFullName(Player player) {
        if (player == null) return "";
        String name = player.getName() != null ? player.getName().trim() : "";
        String lastName = player.getLastName() != null ? player.getLastName().trim() : "";
        if (name.isBlank() && lastName.isBlank()) {
            return player.getUserName() != null ? player.getUserName() : "";
        }
        if (name.isBlank()) return lastName;
        if (lastName.isBlank()) return name;
        return name + " " + lastName;
    }

    default boolean isAvailable(PlayerMarketProfile profile) {
        return profile != null && profile.isActive() && profile.isVisible();
    }
}