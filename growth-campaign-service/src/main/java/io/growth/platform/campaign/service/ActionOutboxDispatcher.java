package io.growth.platform.campaign.service;

import io.growth.platform.campaign.api.dto.CampaignActionDispatchCommand;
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
import io.growth.platform.campaign.infrastructure.mq.CampaignMQConfig;
import org.apache.rocketmq.spring.core.RocketMQTemplate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;

@Component
public class ActionOutboxDispatcher {

    private static final Logger log = LoggerFactory.getLogger(ActionOutboxDispatcher.class);

    private final ActionRetryOutboxRepository actionRetryOutboxRepository;
    private final CampaignActionExecutionRepository campaignActionExecutionRepository;
    private final CampaignExecutionRepository campaignExecutionRepository;
    private final CampaignDefinitionRepository campaignDefinitionRepository;
    private final CampaignExecutionService campaignExecutionService;
    private final CampaignMetricsRecorder metricsRecorder;
    private final RocketMQTemplate rocketMQTemplate;

    public ActionOutboxDispatcher(ActionRetryOutboxRepository actionRetryOutboxRepository,
                                  CampaignActionExecutionRepository campaignActionExecutionRepository,
                                  CampaignExecutionRepository campaignExecutionRepository,
                                  CampaignDefinitionRepository campaignDefinitionRepository,
                                  CampaignExecutionService campaignExecutionService,
                                  CampaignMetricsRecorder metricsRecorder,
                                  RocketMQTemplate rocketMQTemplate) {
        this.actionRetryOutboxRepository = actionRetryOutboxRepository;
        this.campaignActionExecutionRepository = campaignActionExecutionRepository;
        this.campaignExecutionRepository = campaignExecutionRepository;
        this.campaignDefinitionRepository = campaignDefinitionRepository;
        this.campaignExecutionService = campaignExecutionService;
        this.metricsRecorder = metricsRecorder;
        this.rocketMQTemplate = rocketMQTemplate;
    }

    @Scheduled(fixedDelayString = "${growth.campaign.action-dispatcher.fixed-delay-ms:5000}")
    public void dispatchPending() {
        List<ActionRetryOutbox> outboxes = actionRetryOutboxRepository.findDispatchable(LocalDateTime.now(), 100);
        for (ActionRetryOutbox outbox : outboxes) {
            dispatch(outbox);
        }
    }

    void dispatch(ActionRetryOutbox outbox) {
        CampaignActionExecution actionExecution = campaignActionExecutionRepository.findById(outbox.getActionExecutionId())
                .orElse(null);
        CampaignExecution execution = campaignExecutionRepository.findById(outbox.getExecutionId()).orElse(null);
        CampaignDefinition campaign = execution != null
                ? campaignDefinitionRepository.findById(execution.getCampaignId()).orElse(null)
                : null;
        CampaignAction action = campaign != null
                ? campaign.getActions().stream()
                .filter(candidate -> candidate.getStepNo().equals(outbox.getStepNo()))
                .findFirst()
                .orElse(null)
                : null;
        if (actionExecution == null || execution == null || action == null) {
            log.warn("Skip dispatch because execution context is missing, dispatchId={}", outbox.getDispatchId());
            return;
        }

        try {
            CampaignActionDispatchCommand command = new CampaignActionDispatchCommand();
            command.setDispatchId(outbox.getDispatchId());
            command.setCampaignId(outbox.getCampaignId());
            command.setExecutionId(outbox.getExecutionId());
            command.setActionExecutionId(outbox.getActionExecutionId());
            command.setTraceId(outbox.getTraceId());
            command.setUserId(outbox.getUserId());
            command.setTriggerEventId(outbox.getTriggerEventId());
            command.setStepNo(outbox.getStepNo());
            command.setExecutionMode(outbox.getExecutionMode());
            command.setActionType(outbox.getActionType());
            command.setActionProvider(outbox.getActionProvider());
            command.setActionConfig(outbox.getActionConfig());
            command.setOccurredAt(execution.getTriggerTime());

            rocketMQTemplate.syncSend(CampaignMQConfig.TOPIC_CAMPAIGN_ACTION_EXECUTE, command);

            outbox.setStatus(ActionRetryOutboxStatus.DISPATCHED);
            outbox.setLastErrorMessage(null);
            outbox.setNextRetryTime(null);
            outbox.setUpdatedTime(LocalDateTime.now());
            actionRetryOutboxRepository.update(outbox);

            actionExecution.setStatus(io.growth.platform.campaign.api.enums.ActionExecutionStatus.DISPATCHED);
            actionExecution.setMessage("async action dispatched");
            actionExecution.setExecutedTime(LocalDateTime.now());
            campaignActionExecutionRepository.update(actionExecution);
        } catch (Exception ex) {
            int nextRetryCount = (outbox.getRetryCount() != null ? outbox.getRetryCount() : 0) + 1;
            int maxRetryCount = action.getMaxRetryCount() != null ? action.getMaxRetryCount() : 3;
            outbox.setRetryCount(nextRetryCount);
            outbox.setLastErrorMessage(ex.getMessage());
            outbox.setUpdatedTime(LocalDateTime.now());
            metricsRecorder.increment("campaign_action_dispatch_fail_total",
                    "campaignId", String.valueOf(outbox.getCampaignId()),
                    "actionType", outbox.getActionType().name(),
                    "actionProvider", outbox.getActionProvider());
            if (nextRetryCount >= maxRetryCount) {
                outbox.setStatus(ActionRetryOutboxStatus.DEAD_LETTER);
                actionRetryOutboxRepository.update(outbox);
                campaignExecutionService.markExecutionFailedForAction(
                        outbox.getActionExecutionId(),
                        "async action dispatch dead letter: " + ex.getMessage()
                );
            } else {
                outbox.setStatus(ActionRetryOutboxStatus.PENDING);
                outbox.setNextRetryTime(LocalDateTime.now().plusSeconds(30L * nextRetryCount));
                actionRetryOutboxRepository.update(outbox);
            }
            log.warn("Dispatch async action failed, dispatchId={}, retryCount={}", outbox.getDispatchId(), nextRetryCount, ex);
        }
    }
}
