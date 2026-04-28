package io.growth.platform.campaign.infrastructure.mq;

import io.growth.platform.campaign.api.dto.CampaignActionDispatchCommand;
import io.growth.platform.campaign.api.dto.CampaignActionResultEvent;
import io.growth.platform.campaign.api.enums.ActionExecutionStatus;
import io.growth.platform.campaign.domain.model.CampaignAction;
import io.growth.platform.campaign.domain.model.CampaignActionExecution;
import io.growth.platform.campaign.domain.model.CampaignExecution;
import io.growth.platform.campaign.domain.repository.CampaignActionExecutionRepository;
import io.growth.platform.campaign.service.ActionOrchestrator;
import io.growth.platform.campaign.service.action.ActionExecutionResult;
import org.apache.rocketmq.spring.annotation.RocketMQMessageListener;
import org.apache.rocketmq.spring.core.RocketMQListener;
import org.apache.rocketmq.spring.core.RocketMQTemplate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.Objects;

@Component
@RocketMQMessageListener(
        topic = CampaignMQConfig.TOPIC_CAMPAIGN_ACTION_EXECUTE,
        consumerGroup = CampaignMQConfig.CONSUMER_GROUP_CAMPAIGN_ACTION_EXECUTE
)
public class CampaignActionExecuteConsumer implements RocketMQListener<CampaignActionDispatchCommand> {

    private static final Logger log = LoggerFactory.getLogger(CampaignActionExecuteConsumer.class);

    private final CampaignActionExecutionRepository campaignActionExecutionRepository;
    private final ActionOrchestrator actionOrchestrator;
    private final RocketMQTemplate rocketMQTemplate;

    public CampaignActionExecuteConsumer(CampaignActionExecutionRepository campaignActionExecutionRepository,
                                         ActionOrchestrator actionOrchestrator,
                                         RocketMQTemplate rocketMQTemplate) {
        this.campaignActionExecutionRepository = campaignActionExecutionRepository;
        this.actionOrchestrator = actionOrchestrator;
        this.rocketMQTemplate = rocketMQTemplate;
    }

    @Override
    public void onMessage(CampaignActionDispatchCommand command) {
        CampaignActionExecution actionExecution = campaignActionExecutionRepository.findById(command.getActionExecutionId())
                .orElseGet(() -> campaignActionExecutionRepository.findByDispatchId(command.getDispatchId()).orElse(null));
        if (actionExecution == null || !Objects.equals(actionExecution.getDispatchId(), command.getDispatchId())) {
            log.warn("Ignore async action command because action execution is missing, dispatchId={}", command.getDispatchId());
            return;
        }
        if (actionExecution.getStatus() == ActionExecutionStatus.SUCCESS
                || actionExecution.getStatus() == ActionExecutionStatus.FAIL
                || actionExecution.getStatus() == ActionExecutionStatus.DEAD_LETTER) {
            return;
        }

        actionExecution.setStatus(ActionExecutionStatus.RUNNING);
        actionExecution.setMessage("async action running");
        actionExecution.setExecutedTime(LocalDateTime.now());
        campaignActionExecutionRepository.update(actionExecution);

        CampaignAction action = new CampaignAction();
        action.setCampaignId(command.getCampaignId());
        action.setStepNo(command.getStepNo());
        action.setActionType(command.getActionType());
        action.setActionProvider(command.getActionProvider());
        action.setExecutionMode(command.getExecutionMode());
        action.setActionConfig(command.getActionConfig());

        CampaignExecution execution = new CampaignExecution();
        execution.setId(command.getExecutionId());
        execution.setCampaignId(command.getCampaignId());
        execution.setTraceId(command.getTraceId());
        execution.setTriggerEventId(command.getTriggerEventId());
        execution.setUserId(command.getUserId());
        execution.setTriggerTime(command.getOccurredAt());

        ActionExecutionResult result = actionOrchestrator.executeSync(action, execution);

        CampaignActionResultEvent event = new CampaignActionResultEvent();
        event.setDispatchId(command.getDispatchId());
        event.setCampaignId(command.getCampaignId());
        event.setExecutionId(command.getExecutionId());
        event.setActionExecutionId(command.getActionExecutionId());
        event.setTraceId(command.getTraceId());
        event.setStatus(result.getStatus());
        event.setProviderStatus(result.getStatus().name());
        event.setMessage(result.getMessage());
        event.setFinishedAt(LocalDateTime.now());

        rocketMQTemplate.syncSend(CampaignMQConfig.TOPIC_CAMPAIGN_ACTION_RESULT, event);
    }
}
