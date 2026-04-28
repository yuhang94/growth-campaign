package io.growth.platform.campaign.service;

import io.growth.platform.campaign.api.dto.CampaignActionResultEvent;
import io.growth.platform.campaign.api.enums.ActionExecutionMode;
import io.growth.platform.campaign.api.enums.ActionExecutionStatus;
import io.growth.platform.campaign.api.enums.ExecutionStatus;
import io.growth.platform.campaign.domain.model.ActionRetryOutbox;
import io.growth.platform.campaign.domain.model.ActionRetryOutboxStatus;
import io.growth.platform.campaign.domain.model.CampaignAction;
import io.growth.platform.campaign.domain.model.CampaignActionExecution;
import io.growth.platform.campaign.domain.model.CampaignDefinition;
import io.growth.platform.campaign.domain.model.CampaignExecution;
import io.growth.platform.campaign.domain.repository.ActionRetryOutboxRepository;
import io.growth.platform.campaign.domain.repository.CampaignActionExecutionRepository;
import io.growth.platform.campaign.domain.repository.CampaignDefinitionRepository;
import io.growth.platform.campaign.domain.repository.CampaignExecutionRepository;
import io.growth.platform.campaign.service.action.ActionExecutionResult;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

@Service
public class CampaignExecutionService {

    private final CampaignExecutionRepository campaignExecutionRepository;
    private final CampaignActionExecutionRepository campaignActionExecutionRepository;
    private final CampaignDefinitionRepository campaignDefinitionRepository;
    private final ActionRetryOutboxRepository actionRetryOutboxRepository;
    private final ActionOrchestrator actionOrchestrator;
    private final CampaignMetricsRecorder metricsRecorder;

    public CampaignExecutionService(CampaignExecutionRepository campaignExecutionRepository,
                                    CampaignActionExecutionRepository campaignActionExecutionRepository,
                                    CampaignDefinitionRepository campaignDefinitionRepository,
                                    ActionRetryOutboxRepository actionRetryOutboxRepository,
                                    ActionOrchestrator actionOrchestrator,
                                    CampaignMetricsRecorder metricsRecorder) {
        this.campaignExecutionRepository = campaignExecutionRepository;
        this.campaignActionExecutionRepository = campaignActionExecutionRepository;
        this.campaignDefinitionRepository = campaignDefinitionRepository;
        this.actionRetryOutboxRepository = actionRetryOutboxRepository;
        this.actionOrchestrator = actionOrchestrator;
        this.metricsRecorder = metricsRecorder;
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

    @Transactional
    public void execute(CampaignDefinition campaign, CampaignExecution execution) {
        metricsRecorder.increment("campaign_execution_total",
                "campaignCode", campaign.getCampaignCode());
        initializeActionExecutions(campaign, execution);
        continueExecution(campaign, execution);
    }

    public void skip(CampaignExecution execution, String message) {
        execution.setStatus(ExecutionStatus.SKIPPED);
        execution.setMessage(message);
        execution.setFinishedTime(LocalDateTime.now());
        execution.setUpdatedTime(execution.getFinishedTime());
        campaignExecutionRepository.update(execution);
    }

    @Transactional
    public void handleActionResult(CampaignActionResultEvent event) {
        CampaignActionExecution actionExecution = campaignActionExecutionRepository.findById(event.getActionExecutionId())
                .orElseGet(() -> campaignActionExecutionRepository.findByDispatchId(event.getDispatchId()).orElse(null));
        if (actionExecution == null || !Objects.equals(actionExecution.getDispatchId(), event.getDispatchId())) {
            return;
        }
        if (isTerminalActionStatus(actionExecution.getStatus())) {
            return;
        }

        ActionExecutionStatus resultStatus = normalizeResultStatus(event.getStatus());
        actionExecution.setStatus(resultStatus);
        actionExecution.setMessage(event.getMessage());
        actionExecution.setExecutedTime(event.getFinishedAt() != null ? event.getFinishedAt() : LocalDateTime.now());
        campaignActionExecutionRepository.update(actionExecution);
        metricsRecorder.increment(resultStatus == ActionExecutionStatus.SUCCESS
                        ? "campaign_action_result_success_total"
                        : "campaign_action_result_fail_total",
                "campaignId", String.valueOf(event.getCampaignId()),
                "status", resultStatus.name());

        actionRetryOutboxRepository.findByDispatchId(event.getDispatchId()).ifPresent(outbox -> {
            outbox.setStatus(toOutboxStatus(resultStatus));
            outbox.setLastErrorMessage(resultStatus == ActionExecutionStatus.SUCCESS ? null : event.getMessage());
            outbox.setUpdatedTime(LocalDateTime.now());
            actionRetryOutboxRepository.update(outbox);
        });

        CampaignExecution execution = loadExecution(event.getExecutionId());
        if (execution == null) {
            return;
        }
        CampaignDefinition campaign = campaignDefinitionRepository.findById(execution.getCampaignId()).orElse(null);
        if (campaign == null) {
            return;
        }
        if (resultStatus == ActionExecutionStatus.RETRYING) {
            scheduleAsyncRetry(event, actionExecution, campaign);
            execution.setStatus(ExecutionStatus.WAITING_ACTION);
            execution.setMessage(event.getMessage() != null ? event.getMessage() : "async action retry scheduled");
            execution.setUpdatedTime(LocalDateTime.now());
            campaignExecutionRepository.update(execution);
            return;
        }
        if (resultStatus == ActionExecutionStatus.SUCCESS) {
            execution.setStatus(ExecutionStatus.RUNNING);
            execution.setMessage("async action completed, resuming");
            execution.setUpdatedTime(LocalDateTime.now());
            campaignExecutionRepository.update(execution);
            continueExecution(campaign, loadExecution(execution.getId()));
            return;
        }
        finishExecution(loadExecution(execution.getId()), event.getMessage());
    }

    @Transactional
    public void markExecutionFailedForAction(Long actionExecutionId, String message) {
        CampaignActionExecution actionExecution = campaignActionExecutionRepository.findById(actionExecutionId).orElse(null);
        if (actionExecution == null || isTerminalActionStatus(actionExecution.getStatus())) {
            return;
        }
        actionExecution.setStatus(ActionExecutionStatus.DEAD_LETTER);
        actionExecution.setMessage(message);
        actionExecution.setExecutedTime(LocalDateTime.now());
        campaignActionExecutionRepository.update(actionExecution);
        metricsRecorder.increment("campaign_action_dead_letter_total",
                "campaignId", String.valueOf(actionExecution.getCampaignId()));

        CampaignExecution execution = loadExecution(actionExecution.getExecutionId());
        if (execution != null) {
            finishExecution(execution, message);
        }
    }

    @Transactional
    public void markActionTimedOut(Long actionExecutionId, String message) {
        CampaignActionExecution actionExecution = campaignActionExecutionRepository.findById(actionExecutionId).orElse(null);
        if (actionExecution == null || isTerminalActionStatus(actionExecution.getStatus())) {
            return;
        }
        actionExecution.setStatus(ActionExecutionStatus.TIMEOUT);
        actionExecution.setMessage(message);
        actionExecution.setExecutedTime(LocalDateTime.now());
        campaignActionExecutionRepository.update(actionExecution);
        actionRetryOutboxRepository.findByDispatchId(actionExecution.getDispatchId()).ifPresent(outbox -> {
            outbox.setStatus(ActionRetryOutboxStatus.DEAD_LETTER);
            outbox.setLastErrorMessage(message);
            outbox.setUpdatedTime(LocalDateTime.now());
            actionRetryOutboxRepository.update(outbox);
        });

        CampaignExecution execution = loadExecution(actionExecution.getExecutionId());
        if (execution == null) {
            return;
        }
        execution.setStatus(ExecutionStatus.TIMEOUT);
        execution.setMessage(message);
        execution.setFinishedTime(LocalDateTime.now());
        execution.setUpdatedTime(execution.getFinishedTime());
        campaignExecutionRepository.update(execution);
        metricsRecorder.increment("campaign_execution_timeout_total",
                "campaignId", String.valueOf(execution.getCampaignId()));
    }

    private void initializeActionExecutions(CampaignDefinition campaign, CampaignExecution execution) {
        if (execution.getActionExecutions() != null && !execution.getActionExecutions().isEmpty()) {
            return;
        }
        List<CampaignActionExecution> actionExecutions = actionOrchestrator.initialize(execution, campaign.getActions());
        execution.setActionExecutions(actionExecutions);
        campaignActionExecutionRepository.batchInsert(execution.getId(), campaign.getId(), actionExecutions);
    }

    private void continueExecution(CampaignDefinition campaign, CampaignExecution execution) {
        if (execution == null) {
            return;
        }
        execution.setActionExecutions(sortActionExecutions(execution.getActionExecutions()));
        for (CampaignActionExecution actionExecution : execution.getActionExecutions()) {
            if (isTerminalActionStatus(actionExecution.getStatus())) {
                continue;
            }
            if (isWaitingActionStatus(actionExecution.getStatus())) {
                execution.setStatus(ExecutionStatus.WAITING_ACTION);
                execution.setCurrentStepNo(actionExecution.getStepNo());
                execution.setMessage("waiting async action callback");
                execution.setUpdatedTime(LocalDateTime.now());
                campaignExecutionRepository.update(execution);
                return;
            }

            CampaignAction action = findAction(campaign, actionExecution.getStepNo()).orElse(null);
            if (action == null) {
                actionExecution.setStatus(ActionExecutionStatus.FAIL);
                actionExecution.setMessage("action definition not found for step: " + actionExecution.getStepNo());
                actionExecution.setExecutedTime(LocalDateTime.now());
                campaignActionExecutionRepository.update(actionExecution);
                finishExecution(loadExecution(execution.getId()), actionExecution.getMessage());
                return;
            }

            execution.setCurrentStepNo(actionExecution.getStepNo());
            execution.setStatus(ExecutionStatus.RUNNING);
            execution.setUpdatedTime(LocalDateTime.now());
            campaignExecutionRepository.update(execution);

            if (actionExecution.getExecutionMode() == ActionExecutionMode.ASYNC) {
                queueAsyncAction(action, execution, actionExecution);
                return;
            }

            ActionExecutionResult result = actionOrchestrator.executeSync(action, execution);
            actionExecution.setStatus(result.getStatus());
            actionExecution.setMessage(result.getMessage());
            actionExecution.setExecutedTime(LocalDateTime.now());
            campaignActionExecutionRepository.update(actionExecution);

            if (result.getStatus() != ActionExecutionStatus.SUCCESS) {
                finishExecution(loadExecution(execution.getId()), result.getMessage());
                return;
            }
        }
        finishExecution(loadExecution(execution.getId()), null);
    }

    private void queueAsyncAction(CampaignAction action,
                                  CampaignExecution execution,
                                  CampaignActionExecution actionExecution) {
        String dispatchId = UUID.randomUUID().toString().replace("-", "");
        LocalDateTime now = LocalDateTime.now();

        actionExecution.setDispatchId(dispatchId);
        actionExecution.setStatus(ActionExecutionStatus.PENDING_DISPATCH);
        actionExecution.setMessage("action queued for async dispatch");
        actionExecution.setExecutedTime(now);
        campaignActionExecutionRepository.update(actionExecution);
        metricsRecorder.increment("campaign_action_dispatch_total",
                "campaignId", String.valueOf(execution.getCampaignId()),
                "actionType", action.getActionType().name(),
                "actionProvider", action.getActionProvider());

        ActionRetryOutbox outbox = new ActionRetryOutbox();
        outbox.setDispatchId(dispatchId);
        outbox.setActionExecutionId(actionExecution.getId());
        outbox.setCampaignId(execution.getCampaignId());
        outbox.setExecutionId(execution.getId());
        outbox.setTraceId(execution.getTraceId());
        outbox.setUserId(execution.getUserId());
        outbox.setTriggerEventId(execution.getTriggerEventId());
        outbox.setStepNo(action.getStepNo());
        outbox.setExecutionMode(actionExecution.getExecutionMode());
        outbox.setActionType(action.getActionType());
        outbox.setActionProvider(action.getActionProvider());
        outbox.setActionConfig(action.getActionConfig());
        outbox.setStatus(ActionRetryOutboxStatus.PENDING);
        outbox.setRetryCount(0);
        outbox.setNextRetryTime(now);
        outbox.setCreatedTime(now);
        outbox.setUpdatedTime(now);
        actionRetryOutboxRepository.insert(outbox);

        execution.setStatus(ExecutionStatus.WAITING_ACTION);
        execution.setCurrentStepNo(actionExecution.getStepNo());
        execution.setMessage("waiting async action dispatch result");
        execution.setUpdatedTime(now);
        campaignExecutionRepository.update(execution);
    }

    private void finishExecution(CampaignExecution execution, String messageOverride) {
        if (execution == null) {
            return;
        }
        execution.setActionExecutions(sortActionExecutions(execution.getActionExecutions()));

        if (execution.getActionExecutions().stream().anyMatch(action -> isWaitingActionStatus(action.getStatus()))) {
            execution.setStatus(ExecutionStatus.WAITING_ACTION);
            execution.setMessage("waiting async action callback");
            execution.setUpdatedTime(LocalDateTime.now());
            campaignExecutionRepository.update(execution);
            return;
        }

        boolean allSuccess = execution.getActionExecutions().stream()
                .allMatch(action -> action.getStatus() == ActionExecutionStatus.SUCCESS);
        boolean anySuccess = execution.getActionExecutions().stream()
                .anyMatch(action -> action.getStatus() == ActionExecutionStatus.SUCCESS);
        boolean anyFailure = execution.getActionExecutions().stream()
                .anyMatch(action -> isFailureActionStatus(action.getStatus()));

        execution.setFinishedTime(LocalDateTime.now());
        execution.setUpdatedTime(execution.getFinishedTime());
        if (allSuccess) {
            execution.setStatus(ExecutionStatus.SUCCESS);
            execution.setMessage(messageOverride != null ? messageOverride : "all actions executed");
            metricsRecorder.increment("campaign_execution_success_total",
                    "campaignId", String.valueOf(execution.getCampaignId()));
        } else if (anyFailure && anySuccess) {
            execution.setStatus(ExecutionStatus.PARTIAL_FAIL);
            execution.setMessage(messageOverride != null ? messageOverride : "partial actions failed");
            metricsRecorder.increment("campaign_execution_fail_total",
                    "campaignId", String.valueOf(execution.getCampaignId()),
                    "status", ExecutionStatus.PARTIAL_FAIL.name());
        } else if (anyFailure) {
            execution.setStatus(ExecutionStatus.FAIL);
            execution.setMessage(messageOverride != null ? messageOverride : "campaign execution failed");
            metricsRecorder.increment("campaign_execution_fail_total",
                    "campaignId", String.valueOf(execution.getCampaignId()),
                    "status", ExecutionStatus.FAIL.name());
        } else {
            execution.setStatus(ExecutionStatus.RUNNING);
            execution.setFinishedTime(null);
            execution.setMessage(messageOverride != null ? messageOverride : execution.getMessage());
        }
        campaignExecutionRepository.update(execution);
    }

    private CampaignExecution loadExecution(Long executionId) {
        return campaignExecutionRepository.findById(executionId).orElse(null);
    }

    private List<CampaignActionExecution> sortActionExecutions(List<CampaignActionExecution> actionExecutions) {
        return actionExecutions.stream()
                .sorted(Comparator.comparing(CampaignActionExecution::getStepNo))
                .toList();
    }

    private Optional<CampaignAction> findAction(CampaignDefinition campaign, Integer stepNo) {
        return campaign.getActions().stream()
                .filter(action -> Objects.equals(action.getStepNo(), stepNo))
                .findFirst();
    }

    private boolean isWaitingActionStatus(ActionExecutionStatus status) {
        return status == ActionExecutionStatus.PENDING_DISPATCH
                || status == ActionExecutionStatus.DISPATCHED
                || status == ActionExecutionStatus.RUNNING
                || status == ActionExecutionStatus.RETRYING;
    }

    private boolean isTerminalActionStatus(ActionExecutionStatus status) {
        return status == ActionExecutionStatus.SUCCESS
                || status == ActionExecutionStatus.FAIL
                || status == ActionExecutionStatus.DEAD_LETTER
                || status == ActionExecutionStatus.SKIPPED
                || status == ActionExecutionStatus.TIMEOUT;
    }

    private boolean isFailureActionStatus(ActionExecutionStatus status) {
        return status == ActionExecutionStatus.FAIL
                || status == ActionExecutionStatus.DEAD_LETTER
                || status == ActionExecutionStatus.TIMEOUT;
    }

    private ActionExecutionStatus normalizeResultStatus(ActionExecutionStatus status) {
        if (status == null
                || status == ActionExecutionStatus.RUNNING
                || status == ActionExecutionStatus.DISPATCHED
                || status == ActionExecutionStatus.PENDING_DISPATCH) {
            return ActionExecutionStatus.FAIL;
        }
        return status;
    }

    private ActionRetryOutboxStatus toOutboxStatus(ActionExecutionStatus status) {
        if (status == ActionExecutionStatus.SUCCESS) {
            return ActionRetryOutboxStatus.SUCCESS;
        }
        if (status == ActionExecutionStatus.RETRYING) {
            return ActionRetryOutboxStatus.PENDING;
        }
        return ActionRetryOutboxStatus.FAIL;
    }

    private void scheduleAsyncRetry(CampaignActionResultEvent event,
                                    CampaignActionExecution actionExecution,
                                    CampaignDefinition campaign) {
        actionRetryOutboxRepository.findByDispatchId(event.getDispatchId()).ifPresent(outbox -> {
            CampaignAction action = findAction(campaign, actionExecution.getStepNo()).orElse(null);
            int maxRetryCount = action != null && action.getMaxRetryCount() != null ? action.getMaxRetryCount() : 3;
            int nextRetryCount = (outbox.getRetryCount() != null ? outbox.getRetryCount() : 0) + 1;
            if (nextRetryCount >= maxRetryCount) {
                outbox.setRetryCount(nextRetryCount);
                outbox.setStatus(ActionRetryOutboxStatus.DEAD_LETTER);
                outbox.setLastErrorMessage(event.getMessage());
                outbox.setUpdatedTime(LocalDateTime.now());
                actionRetryOutboxRepository.update(outbox);
                markExecutionFailedForAction(actionExecution.getId(),
                        "async action retry exceeded max count: " + event.getMessage());
                return;
            }

            outbox.setRetryCount(nextRetryCount);
            outbox.setStatus(ActionRetryOutboxStatus.PENDING);
            outbox.setLastErrorMessage(event.getMessage());
            outbox.setNextRetryTime(LocalDateTime.now().plusSeconds(30L * nextRetryCount));
            outbox.setUpdatedTime(LocalDateTime.now());
            actionRetryOutboxRepository.update(outbox);
        });
    }
}
