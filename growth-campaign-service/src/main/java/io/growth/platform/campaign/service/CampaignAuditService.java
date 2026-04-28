package io.growth.platform.campaign.service;

import io.growth.platform.campaign.api.dto.NormalizedBehaviorEvent;
import io.growth.platform.campaign.domain.model.CampaignDefinition;
import io.growth.platform.campaign.domain.model.CampaignTriggerAudit;
import io.growth.platform.campaign.domain.repository.CampaignTriggerAuditRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
public class CampaignAuditService {

    private final CampaignTriggerAuditRepository auditRepository;

    public CampaignAuditService(CampaignTriggerAuditRepository auditRepository) {
        this.auditRepository = auditRepository;
    }

    public void audit(NormalizedBehaviorEvent event,
                      CampaignDefinition campaign,
                      String segmentMatchResult,
                      String frequencyResult,
                      String finalDecision,
                      String decisionReason) {
        CampaignTriggerAudit audit = new CampaignTriggerAudit();
        audit.setTraceId(event.getTraceId());
        audit.setEventId(event.getEventId());
        audit.setEventName(event.getEventName());
        audit.setCampaignId(campaign.getId());
        audit.setUserId(event.getUserId());
        audit.setExecutionMode(resolveExecutionMode(campaign));
        audit.setSegmentMatchResult(segmentMatchResult);
        audit.setFrequencyResult(frequencyResult);
        audit.setFinalDecision(finalDecision);
        audit.setDecisionReason(decisionReason);
        audit.setCreatedTime(LocalDateTime.now());
        auditRepository.insert(audit);
    }

    private String resolveExecutionMode(CampaignDefinition campaign) {
        boolean hasSync = campaign.getActions().stream()
                .anyMatch(action -> action.getExecutionMode() == io.growth.platform.campaign.api.enums.ActionExecutionMode.SYNC);
        boolean hasAsync = campaign.getActions().stream()
                .anyMatch(action -> action.getExecutionMode() == io.growth.platform.campaign.api.enums.ActionExecutionMode.ASYNC);
        if (hasSync && hasAsync) {
            return "MIXED";
        }
        return hasAsync ? "ASYNC" : "SYNC";
    }
}
