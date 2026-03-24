package io.growth.platform.campaign.service;

import io.growth.platform.campaign.api.enums.ActionExecutionStatus;
import io.growth.platform.campaign.domain.model.CampaignAction;
import io.growth.platform.campaign.domain.model.CampaignActionExecution;
import io.growth.platform.campaign.domain.model.CampaignDefinition;
import io.growth.platform.campaign.domain.model.CampaignExecution;
import io.growth.platform.campaign.service.action.ActionExecutionResult;
import io.growth.platform.campaign.service.action.CampaignActionExecutor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;

@Service
public class ActionOrchestrator {

    private final List<CampaignActionExecutor> actionExecutors;

    public ActionOrchestrator(List<CampaignActionExecutor> actionExecutors) {
        this.actionExecutors = actionExecutors;
    }

    public void execute(CampaignDefinition campaign, CampaignExecution execution) {
        List<CampaignAction> sortedActions = campaign.getActions().stream()
                .sorted(Comparator.comparing(CampaignAction::getStepNo))
                .toList();
        for (CampaignAction action : sortedActions) {
            CampaignActionExecution actionExecution = new CampaignActionExecution();
            actionExecution.setExecutionId(execution.getId());
            actionExecution.setCampaignId(campaign.getId());
            actionExecution.setStepNo(action.getStepNo());
            actionExecution.setActionType(action.getActionType());
            actionExecution.setActionProvider(action.getActionProvider());
            actionExecution.setExecutedTime(LocalDateTime.now());
            actionExecution.setCreatedTime(actionExecution.getExecutedTime());

            CampaignActionExecutor executor = actionExecutors.stream()
                    .filter(candidate -> candidate.supports(action.getActionType()))
                    .findFirst()
                    .orElse(null);
            if (executor == null) {
                actionExecution.setStatus(ActionExecutionStatus.FAIL);
                actionExecution.setMessage("no executor for action type: " + action.getActionType());
            } else {
                ActionExecutionResult result = executor.execute(
                        action,
                        campaign.getId(),
                        execution.getId(),
                        execution.getUserId(),
                        execution.getTraceId(),
                        execution.getTriggerEventId()
                );
                actionExecution.setStatus(result.getStatus());
                actionExecution.setMessage(result.getMessage());
            }
            execution.getActionExecutions().add(actionExecution);
        }
    }
}
