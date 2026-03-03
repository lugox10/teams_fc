package com.lugo.teams_fc.infrastructure.repositoriesJPA.implementRepositoriesJPA;

import com.lugo.teams_fc.application.dto.suscriptionDTO.MatchQuotaInfo;
import com.lugo.teams_fc.domain.model.Subscription;
import com.lugo.teams_fc.domain.model.SubscriptionStatus;
import com.lugo.teams_fc.domain.repositories.SubscriptionRepository;
import com.lugo.teams_fc.infrastructure.repositoriesJPA.DataSubscriptionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
@RequiredArgsConstructor
public class JpaSubscriptionRepository implements SubscriptionRepository {

    private final DataSubscriptionRepository dataRepo;

    @Override
    public Subscription save(Subscription subscription) {
        return dataRepo.save(subscription);
    }

    @Override
    public Optional<Subscription> findById(Long id) {
        return dataRepo.findById(id);
    }

    @Override
    public List<Subscription> findAll() {
        return dataRepo.findAll();
    }

    @Override
    public void deleteById(Long id) {
        dataRepo.deleteById(id);
    }

    @Override
    public Optional<Subscription> findByLeagueIdAndStatus(Long leagueId, SubscriptionStatus status) {
        return dataRepo.findByLeagueIdAndStatus(leagueId, status);
    }

    @Override
    public List<Subscription> findByLeagueId(Long leagueId) {
        return dataRepo.findByLeagueId(leagueId);
    }

    @Override
    public Optional<Subscription> findByStripeSubscriptionId(String stripeSubscriptionId) {
        return dataRepo.findByStripeSubscriptionId(stripeSubscriptionId);
    }

    @Override
    public Optional<Subscription> findByGatewaySubscriptionId(String gatewaySubscriptionId) {
        return dataRepo.findByGatewaySubscriptionId(gatewaySubscriptionId);
    }


}