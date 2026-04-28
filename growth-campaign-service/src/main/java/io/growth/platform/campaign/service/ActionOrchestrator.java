package io.growth.platform.campaign.service;

import io.growth.platform.campaign.api.dto.CampaignActionDispatchCommand;
import io.growth.platform.campaign.api.enums.ActionExecutionMode;
import io.growth.platform.campaign.api.enums.ActionExecutionStatus;
import io.growth.platform.campaign.domain.model.CampaignAction;
import io.growth.platform.campaign.domain.model.CampaignActionExecution;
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

    public List<CampaignActionExecution> initialize(CampaignExecution execution, List<CampaignAction> actions) {
        return actions.stream()
                .sorted(Comparator.comparing(CampaignAction::getStepNo))
                .map(action -> initializeActionExecution(execution, action))
                .toList();
    }

    public ActionExecutionResult executeSync(CampaignAction action, CampaignExecution execution) {
        CampaignActionExecutor executor = resolveExecutor(action);
        if (executor == null) {
            return new ActionExecutionResult(
                    ActionExecutionStatus.FAIL,
                    "no executor for action type: " + action.getActionType()
            );
        }
        return executor.execute(
                action,
                execution.getCampaignId(),
                execution.getId(),
                execution.getUserId(),
                execution.getTraceId(),
                execution.getTriggerEventId()
        );
    }

    public CampaignActionDispatchCommand buildDispatchCommand(CampaignAction action,
                                                             CampaignExecution execution,
                                                             CampaignActionExecution actionExecution) {
        CampaignActionDispatchCommand command = new CampaignActionDispatchCommand();
        command.setDispatchId(actionExecution.getDispatchId());
        command.setCampaignId(execution.getCampaignId());
        command.setExecutionId(execution.getId());
        command.setActionExecutionId(actionExecution.getId());
        command.setTraceId(execution.getTraceId());
        command.setUserId(execution.getUserId());
        command.setTriggerEventId(execution.getTriggerEventId());
        command.setStepNo(action.getStepNo());
        command.setExecutionMode(actionExecution.getExecutionMode());
        command.setActionType(action.getActionType());
        command.setActionProvider(action.getActionProvider());
        command.setActionConfig(action.getActionConfig());
        command.setOccurredAt(execution.getTriggerTime());
        return command;
    }

    public CampaignActionExecution initializeActionExecution(CampaignExecution execution, CampaignAction action) {
        CampaignActionExecution actionExecution = new CampaignActionExecution();
        actionExecution.setExecutionId(execution.getId());
        actionExecution.setCampaignId(execution.getCampaignId());
        actionExecution.setStepNo(action.getStepNo());
        actionExecution.setActionType(action.getActionType());
        actionExecution.setActionProvider(action.getActionProvider());
        actionExecution.setExecutionMode(action.getExecutionMode() != null
                ? action.getExecutionMode()
                : ActionExecutionMode.SYNC);
        actionExecution.setStatus(ActionExecutionStatus.INIT);
        actionExecution.setMessage("action initialized");
        actionExecution.setExecutedTime(LocalDateTime.now());
        actionExecution.setCreatedTime(actionExecution.getExecutedTime());
        return actionExecution;
    }

    private CampaignActionExecutor resolveExecutor(CampaignAction action) {
        return actionExecutors.stream()
                .filter(candidate -> candidate.supports(action.getActionType()))
                .findFirst()
                .orElse(null);
    }
}
