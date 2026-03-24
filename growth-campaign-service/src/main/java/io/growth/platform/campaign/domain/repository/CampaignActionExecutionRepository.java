package io.growth.platform.campaign.domain.repository;

import io.growth.platform.campaign.domain.model.CampaignActionExecution;

import java.util.List;

public interface CampaignActionExecutionRepository {

    void batchInsert(Long executionId, Long campaignId, List<CampaignActionExecution> actionExecutions);

    List<CampaignActionExecution> findByExecutionId(Long executionId);
}
