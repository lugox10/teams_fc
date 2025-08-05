package com.lugo.teams_fc.infrastructure.thymeleaf;

import org.springframework.stereotype.Component;

@Component
public class RankingHelper {

    public String getColorClassForIndex(int index) {
        return switch (index) {
            case 0 -> "table-warning fw-bold";
            case 1 -> "table-secondary";
            case 2 -> "table-bronze";
            default -> "";
        };
    }
}
