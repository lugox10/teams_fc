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
        LIMITS.put(SubscriptionPlan.FREE, new PlanLimits(60, 1, 4, false));
        LIMITS.put(SubscriptionPlan.BASIC, new PlanLimits(120, 2, 8, true));
        LIMITS.put(SubscriptionPlan.PRO, new PlanLimits(180, 4, 16, true));
        LIMITS.put(SubscriptionPlan.UNLIMITED, new PlanLimits(Integer.MAX_VALUE, Integer.MAX_VALUE, Integer.MAX_VALUE, true));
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