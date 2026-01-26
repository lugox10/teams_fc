package com.lugo.teams_fc.infrastructure.thymeleaf;

import org.springframework.stereotype.Component;

@Component
public class RankingHelper {
    public String getMedalEmoji(int index) {
        switch(index) {
            case 0: return "🥇";
            case 1: return "🥈";
            case 2: return "🥉";
            default: return "";
        }
    }
    public String getColorClassForIndex(int index) {
        switch(index) {
            case 0: return "text-warning";
            case 1: return "text-secondary";
            case 2: return "text-muted";
            default: return "";
        }
    }
}
