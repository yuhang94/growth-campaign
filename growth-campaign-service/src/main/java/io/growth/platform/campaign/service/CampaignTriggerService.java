package io.growth.platform.campaign.service;

import io.growth.platform.campaign.api.dto.CampaignExecutionDTO;
import io.growth.platform.campaign.api.dto.FrequencyCheckAcquireResult;
import io.growth.platform.campaign.api.dto.NormalizedBehaviorEvent;
import io.growth.platform.campaign.api.dto.ProfileSegmentMatchRequest;
import io.growth.platform.campaign.api.dto.ProfileSegmentMatchResult;
import io.growth.platform.campaign.client.ProfileSegmentClient;
import io.growth.platform.campaign.domain.model.CampaignDefinition;
import io.growth.platform.campaign.domain.model.CampaignExecution;
import io.growth.platform.campaign.domain.repository.CampaignDefinitionRepository;
import io.growth.platform.campaign.infrastructure.mq.CampaignMQConfig;
import io.growth.platform.common.core.result.Result;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
public class CampaignTriggerService {

    private static final Logger log = LoggerFactory.getLogger(CampaignTriggerService.class);

    private final CampaignDefinitionRepository campaignDefinitionRepository;
    private final ProfileSegmentClient segmentClient;
    private final FrequencyControlService frequencyControlService;
    private final CampaignExecutionService campaignExecutionService;
    private final CampaignAssembler campaignAssembler;
    private final CampaignEventConsumeService campaignEventConsumeService;
    private final CampaignAuditService campaignAuditService;
    private final CampaignMetricsRecorder metricsRecorder;
    private final TriggerConditionEvaluator triggerConditionEvaluator;

    public CampaignTriggerService(CampaignDefinitionRepository campaignDefinitionRepository,
                                  ProfileSegmentClient segmentClient,
                                  FrequencyControlService frequencyControlService,
                                  CampaignExecutionService campaignExecutionService,
                                  CampaignAssembler campaignAssembler,
                                  CampaignEventConsumeService campaignEventConsumeService,
                                  CampaignAuditService campaignAuditService,
                                  CampaignMetricsRecorder metricsRecorder,
                                  TriggerConditionEvaluator triggerConditionEvaluator) {
        this.campaignDefinitionRepository = campaignDefinitionRepository;
        this.segmentClient = segmentClient;
        this.frequencyControlService = frequencyControlService;
        this.campaignExecutionService = campaignExecutionService;
        this.campaignAssembler = campaignAssembler;
        this.campaignEventConsumeService = campaignEventConsumeService;
        this.campaignAuditService = campaignAuditService;
        this.metricsRecorder = metricsRecorder;
        this.triggerConditionEvaluator = triggerConditionEvaluator;
    }

    public List<CampaignExecutionDTO> handleNormalizedEvent(NormalizedBehaviorEvent event) {
        return handleNormalizedEvent(CampaignMQConfig.TOPIC_PROFILE_BEHAVIOR_EVENT_NORMALIZED, event);
    }

    public List<CampaignExecutionDTO> handleNormalizedEvent(String sourceTopic, NormalizedBehaviorEvent event) {
        metricsRecorder.increment("campaign_trigger_event_total",
                "eventName", safe(event.getEventName()));
        if (!campaignEventConsumeService.beginConsume(sourceTopic, event)) {
            log.info("Skip duplicate event consume: sourceTopic={}, eventId={}, eventName={}, userId={}",
                    sourceTopic, event.getEventId(), event.getEventName(), event.getUserId());
            return List.of();
        }

        try {
            List<CampaignExecutionDTO> results = handleMatchedCampaigns(event);
            campaignEventConsumeService.markDone(sourceTopic, event.getEventId());
            return results;
        } catch (RuntimeException ex) {
            campaignEventConsumeService.markFail(sourceTopic, event.getEventId());
            throw ex;
        }
    }

    private List<CampaignExecutionDTO> handleMatchedCampaigns(NormalizedBehaviorEvent event) {
        List<CampaignExecutionDTO> results = new ArrayList<>();
        for (CampaignDefinition campaign : campaignDefinitionRepository.findOnlineByEventName(event.getEventName())) {
            if (!isInActiveWindow(campaign, event.getOccurredAt())) {
                campaignAuditService.audit(event, campaign, "UNKNOWN", "UNKNOWN", "SKIPPED", "campaign not in active window");
                continue;
            }

            String failedConditionKey = triggerConditionEvaluator.findFirstFailedCondition(campaign.getTriggerRule(), event);
            if (failedConditionKey != null) {
                metricsRecorder.increment("campaign_trigger_condition_not_match_total",
                        "campaignCode", campaign.getCampaignCode(),
                        "eventName", safe(event.getEventName()));
                campaignAuditService.audit(event, campaign, "UNKNOWN", "UNKNOWN", "SKIPPED",
                        "trigger condition not matched: " + failedConditionKey);
                continue;
            }

            ProfileSegmentMatchResult matchResult = matchSegment(campaign, event);
            if (matchResult == null || !Boolean.TRUE.equals(matchResult.getMatched())) {
                metricsRecorder.increment("campaign_trigger_segment_not_match_total",
                        "campaignCode", campaign.getCampaignCode(),
                        "eventName", safe(event.getEventName()));
                campaignAuditService.audit(event, campaign, "NOT_MATCHED", "UNKNOWN", "SKIPPED", "segment not matched");
                continue;
            }

            CampaignExecution execution = campaignExecutionService.createExecution(
                    campaign,
                    event.getTraceId(),
                    event.getEventId(),
                    event.getUserId(),
                    event.getOccurredAt()
            );
            if (!campaignExecutionService.reserve(execution)) {
                campaignAuditService.audit(event, campaign, "MATCHED", "UNKNOWN", "SKIPPED", "campaign execution duplicated");
                continue;
            }

            FrequencyCheckAcquireResult frequencyResult = frequencyControlService.checkAndAcquire(campaign, execution);
            if (!Boolean.TRUE.equals(frequencyResult.getAllowed())) {
                metricsRecorder.increment("campaign_trigger_frequency_reject_total",
                        "campaignCode", campaign.getCampaignCode(),
                        "eventName", safe(event.getEventName()));
                campaignExecutionService.skip(execution,
                        frequencyResult.getReason() != null ? frequencyResult.getReason() : "frequency limited");
                campaignAuditService.audit(event, campaign, "MATCHED", "REJECTED", "SKIPPED", execution.getMessage());
                results.add(campaignAssembler.toExecutionDTO(execution));
                continue;
            }

            metricsRecorder.increment("campaign_trigger_match_total",
                    "campaignCode", campaign.getCampaignCode(),
                    "eventName", safe(event.getEventName()));
            campaignExecutionService.execute(campaign, execution);
            campaignAuditService.audit(event, campaign, "MATCHED", "PASSED", "TRIGGERED", execution.getMessage());
            results.add(campaignAssembler.toExecutionDTO(execution));
        }
        return results;
    }

    private ProfileSegmentMatchResult matchSegment(CampaignDefinition campaign, NormalizedBehaviorEvent event) {
        ProfileSegmentMatchRequest matchRequest = new ProfileSegmentMatchRequest();
        matchRequest.setSegmentId(campaign.getTriggerRule().getSegmentId());
        matchRequest.setUserId(event.getUserId());
        matchRequest.setContextTime(event.getOccurredAt());
        Result<ProfileSegmentMatchResult> matchResponse = segmentClient.match(matchRequest);
        return matchResponse != null ? matchResponse.getData() : null;
    }

    private boolean isInActiveWindow(CampaignDefinition campaign, LocalDateTime occurredAt) {
        LocalDateTime eventTime = occurredAt != null ? occurredAt : LocalDateTime.now();
        if (campaign.getStartTime() != null && eventTime.isBefore(campaign.getStartTime())) {
            return false;
        }
        return campaign.getEndTime() == null || !eventTime.isAfter(campaign.getEndTime());
    }

    private String safe(String value) {
        return value != null ? value : "unknown";
    }
}
