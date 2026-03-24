package io.growth.platform.campaign.domain.repository;

import io.growth.platform.campaign.domain.model.CampaignExecution;

import java.util.Optional;

public interface CampaignExecutionRepository {

    void insert(CampaignExecution execution);

    boolean reserve(CampaignExecution execution);

    void update(CampaignExecution execution);

    Optional<CampaignExecution> findById(Long id);

    Optional<CampaignExecution> findByDedupKey(Long campaignId, String triggerEventId, String userId);
}
