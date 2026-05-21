package com.lugo.teams_fc.application.service.services;

import com.lugo.teams_fc.domain.model.PlanLimits;
import com.lugo.teams_fc.domain.model.SubscriptionPlan;

public interface PlanLimitsService {
    PlanLimits getLimitsForPlan(SubscriptionPlan plan);
}