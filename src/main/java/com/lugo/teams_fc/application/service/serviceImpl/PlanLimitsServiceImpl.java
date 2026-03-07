package com.lugo.teams_fc.application.service.serviceImpl;

import com.lugo.teams_fc.application.service.PlanLimitsService;
import com.lugo.teams_fc.domain.model.PlanLimits;
import com.lugo.teams_fc.domain.model.SubscriptionPlan;
import org.springframework.stereotype.Service;

import java.util.EnumMap;
import java.util.Map;

@Service
public class PlanLimitsServiceImpl implements PlanLimitsService {

    private static final Map<SubscriptionPlan, PlanLimits> LIMITS = new EnumMap<>(SubscriptionPlan.class);

    static {
        LIMITS.put(SubscriptionPlan.FREE, new PlanLimits(40, 5, false, false));
        LIMITS.put(SubscriptionPlan.BASIC, new PlanLimits(40, 4, true, false));
        LIMITS.put(SubscriptionPlan.BASIC_PLUS, new PlanLimits(80, 8, true, false));
        LIMITS.put(SubscriptionPlan.PRO, new PlanLimits(120, 12, true, false));
        LIMITS.put(SubscriptionPlan.ELITE, new PlanLimits(180, 16, true, true)); // PREM permite ligas privadas
        LIMITS.put(SubscriptionPlan.PREMIUM, new PlanLimits(500, 25, true, true));
        LIMITS.put(SubscriptionPlan.UNLIMITED_YEAR, new PlanLimits(-1, -1, false, true)); // -1 = ilimitado
    }

    @Override
    public PlanLimits getLimitsForPlan(SubscriptionPlan plan) {
        PlanLimits limits = LIMITS.get(plan);
        if (limits == null) {
            throw new IllegalArgumentException("Plan no soportado: " + plan);
        }
        return limits;
    }
}