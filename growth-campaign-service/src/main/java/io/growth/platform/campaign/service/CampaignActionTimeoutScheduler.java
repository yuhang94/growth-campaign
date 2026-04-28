package io.growth.platform.campaign.service;

import io.growth.platform.campaign.api.enums.ActionExecutionStatus;
import io.growth.platform.campaign.domain.model.CampaignAction;
import io.growth.platform.campaign.domain.model.CampaignActionExecution;
import io.growth.platform.campaign.domain.model.CampaignDefinition;
import io.growth.platform.campaign.domain.model.CampaignExecution;
import io.growth.platform.campaign.domain.repository.CampaignActionExecutionRepository;
import io.growth.platform.campaign.domain.repository.CampaignDefinitionRepository;
import io.growth.platform.campaign.domain.repository.CampaignExecutionRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;

@Component
public class CampaignActionTimeoutScheduler {

    private static final Logger log = LoggerFactory.getLogger(CampaignActionTimeoutScheduler.class);

    private final CampaignActionExecutionRepository actionExecutionRepository;
    private final CampaignExecutionRepository executionRepository;
    private final CampaignDefinitionRepository definitionRepository;
    private final CampaignExecutionService campaignExecutionService;

    public CampaignActionTimeoutScheduler(CampaignActionExecutionRepository actionExecutionRepository,
                                          CampaignExecutionRepository executionRepository,
                                          CampaignDefinitionRepository definitionRepository,
                                          CampaignExecutionService campaignExecutionService) {
        this.actionExecutionRepository = actionExecutionRepository;
        this.executionRepository = executionRepository;
        this.definitionRepository = definitionRepository;
        this.campaignExecutionService = campaignExecutionService;
    }

    @Scheduled(fixedDelayString = "${growth.campaign.action-timeout.fixed-delay-ms:15000}")
    public void scanTimeoutActions() {
        List<CampaignActionExecution> candidates = actionExecutionRepository.findByStatuses(
                List.of(
                        ActionExecutionStatus.PENDING_DISPATCH,
                        ActionExecutionStatus.DISPATCHED,
                        ActionExecutionStatus.RUNNING,
                        ActionExecutionStatus.RETRYING
                ),
                100
        );
        LocalDateTime now = LocalDateTime.now();
        for (CampaignActionExecution actionExecution : candidates) {
            if (actionExecution.getExecutedTime() == null) {
                continue;
            }
            CampaignExecution execution = executionRepository.findById(actionExecution.getExecutionId()).orElse(null);
            if (execution == null) {
                continue;
            }
            CampaignDefinition campaign = definitionRepository.findById(execution.getCampaignId()).orElse(null);
            if (campaign == null) {
                continue;
            }
            CampaignAction action = campaign.getActions().stream()
                    .filter(candidate -> candidate.getStepNo().equals(actionExecution.getStepNo()))
                    .findFirst()
                    .orElse(null);
            if (action == null) {
                continue;
            }
            int timeoutSec = action.getTimeoutSec() != null ? action.getTimeoutSec() : 300;
            if (actionExecution.getExecutedTime().plusSeconds(timeoutSec).isAfter(now)) {
                continue;
            }
            log.warn("Campaign action timeout detected: campaignId={}, executionId={}, actionExecutionId={}, stepNo={}",
                    actionExecution.getCampaignId(), actionExecution.getExecutionId(), actionExecution.getId(), actionExecution.getStepNo());
            campaignExecutionService.markActionTimedOut(
                    actionExecution.getId(),
                    "async action timeout after " + timeoutSec + "s"
            );
        }
    }
}
