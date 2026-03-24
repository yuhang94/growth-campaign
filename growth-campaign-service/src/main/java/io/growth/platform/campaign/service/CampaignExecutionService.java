package io.growth.platform.campaign.service;

import io.growth.platform.campaign.api.enums.ActionExecutionStatus;
import io.growth.platform.campaign.api.enums.ExecutionStatus;
import io.growth.platform.campaign.domain.model.CampaignDefinition;
import io.growth.platform.campaign.domain.model.CampaignExecution;
import io.growth.platform.campaign.domain.repository.CampaignActionExecutionRepository;
import io.growth.platform.campaign.domain.repository.CampaignExecutionRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
public class CampaignExecutionService {

    private final CampaignExecutionRepository campaignExecutionRepository;
    private final CampaignActionExecutionRepository campaignActionExecutionRepository;
    private final ActionOrchestrator actionOrchestrator;

    public CampaignExecutionService(CampaignExecutionRepository campaignExecutionRepository,
                                    CampaignActionExecutionRepository campaignActionExecutionRepository,
                                    ActionOrchestrator actionOrchestrator) {
        this.campaignExecutionRepository = campaignExecutionRepository;
        this.campaignActionExecutionRepository = campaignActionExecutionRepository;
        this.actionOrchestrator = actionOrchestrator;
    }

    public CampaignExecution createExecution(CampaignDefinition campaign,
                                             String traceId,
                                             String triggerEventId,
                                             String userId,
                                             LocalDateTime triggerTime) {
        CampaignExecution execution = new CampaignExecution();
        execution.setCampaignId(campaign.getId());
        execution.setTraceId(traceId);
        execution.setTriggerEventId(triggerEventId);
        execution.setUserId(userId);
        execution.setSegmentId(campaign.getTriggerRule().getSegmentId());
        execution.setStatus(ExecutionStatus.RUNNING);
        execution.setMessage("campaign matched");
        execution.setTriggerTime(triggerTime != null ? triggerTime : LocalDateTime.now());
        execution.setCreatedTime(LocalDateTime.now());
        execution.setUpdatedTime(execution.getCreatedTime());
        return execution;
    }

    public boolean reserve(CampaignExecution execution) {
        return campaignExecutionRepository.reserve(execution);
    }

    public void execute(CampaignDefinition campaign, CampaignExecution execution) {
        actionOrchestrator.execute(campaign, execution);
        finishExecution(campaign, execution);
    }

    public void skip(CampaignExecution execution, String message) {
        execution.setStatus(ExecutionStatus.SKIPPED);
        execution.setMessage(message);
        execution.setFinishedTime(java.time.LocalDateTime.now());
        execution.setUpdatedTime(execution.getFinishedTime());
        campaignExecutionRepository.update(execution);
    }

    private void finishExecution(CampaignDefinition campaign, CampaignExecution execution) {
        execution.setFinishedTime(LocalDateTime.now());
        execution.setUpdatedTime(execution.getFinishedTime());
        if (execution.getActionExecutions().stream().allMatch(a -> a.getStatus() == ActionExecutionStatus.SUCCESS)) {
            execution.setStatus(ExecutionStatus.SUCCESS);
            execution.setMessage("all actions executed");
        } else if (execution.getActionExecutions().stream().anyMatch(a -> a.getStatus() == ActionExecutionStatus.SUCCESS)) {
            execution.setStatus(ExecutionStatus.PARTIAL_FAIL);
            execution.setMessage("partial actions failed");
        } else {
            execution.setStatus(ExecutionStatus.FAIL);
            execution.setMessage("all actions failed");
        }

        campaignActionExecutionRepository.batchInsert(execution.getId(), campaign.getId(), execution.getActionExecutions());
        campaignExecutionRepository.update(execution);
    }
}
