package io.growth.platform.campaign.domain.repository;

import io.growth.platform.campaign.domain.model.CampaignActionExecution;
import io.growth.platform.campaign.api.enums.ActionExecutionStatus;

import java.util.List;
import java.util.Optional;

public interface CampaignActionExecutionRepository {

    void batchInsert(Long executionId, Long campaignId, List<CampaignActionExecution> actionExecutions);

    void update(CampaignActionExecution actionExecution);

    Optional<CampaignActionExecution> findById(Long id);

    Optional<CampaignActionExecution> findByDispatchId(String dispatchId);

    List<CampaignActionExecution> findByStatuses(List<ActionExecutionStatus> statuses, int limit);

    List<CampaignActionExecution> findByExecutionId(Long executionId);
}
