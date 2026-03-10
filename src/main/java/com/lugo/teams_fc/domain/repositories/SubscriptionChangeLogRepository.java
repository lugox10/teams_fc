package com.lugo.teams_fc.domain.repositories;

import com.lugo.teams_fc.domain.model.SubscriptionChangeLog;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SubscriptionChangeLogRepository extends JpaRepository<SubscriptionChangeLog, Long> {
}