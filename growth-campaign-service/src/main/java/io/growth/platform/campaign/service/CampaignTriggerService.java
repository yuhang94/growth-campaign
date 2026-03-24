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
import io.growth.platform.common.core.result.Result;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
public class CampaignTriggerService {

    private final CampaignDefinitionRepository campaignDefinitionRepository;
    private final ProfileSegmentClient segmentClient;
    private final FrequencyControlService frequencyControlService;
    private final CampaignExecutionService campaignExecutionService;
    private final CampaignAssembler campaignAssembler;

    public CampaignTriggerService(CampaignDefinitionRepository campaignDefinitionRepository,
                                  ProfileSegmentClient segmentClient,
                                  FrequencyControlService frequencyControlService,
                                  CampaignExecutionService campaignExecutionService,
                                  CampaignAssembler campaignAssembler) {
        this.campaignDefinitionRepository = campaignDefinitionRepository;
        this.segmentClient = segmentClient;
        this.frequencyControlService = frequencyControlService;
        this.campaignExecutionService = campaignExecutionService;
        this.campaignAssembler = campaignAssembler;
    }

    public List<CampaignExecutionDTO> handleNormalizedEvent(NormalizedBehaviorEvent event) {
        List<CampaignExecutionDTO> results = new ArrayList<>();
        for (CampaignDefinition campaign : campaignDefinitionRepository.findOnlineByEventName(event.getEventName())) {
            if (!isInActiveWindow(campaign, event.getOccurredAt())) {
                continue;
            }

            ProfileSegmentMatchRequest matchRequest = new ProfileSegmentMatchRequest();
            matchRequest.setSegmentId(campaign.getTriggerRule().getSegmentId());
            matchRequest.setUserId(event.getUserId());
            matchRequest.setContextTime(event.getOccurredAt());
            Result<ProfileSegmentMatchResult> matchResponse = segmentClient.match(matchRequest);
            ProfileSegmentMatchResult matchResult = matchResponse != null ? matchResponse.getData() : null;
            if (matchResult == null || !Boolean.TRUE.equals(matchResult.getMatched())) {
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
                continue;
            }

            FrequencyCheckAcquireResult frequencyResult = frequencyControlService.checkAndAcquire(campaign, execution);
            if (!Boolean.TRUE.equals(frequencyResult.getAllowed())) {
                campaignExecutionService.skip(execution,
                        frequencyResult.getReason() != null ? frequencyResult.getReason() : "frequency limited");
                results.add(campaignAssembler.toExecutionDTO(execution));
                continue;
            }

            campaignExecutionService.execute(campaign, execution);
            results.add(campaignAssembler.toExecutionDTO(execution));
        }
        return results;
    }

    private boolean isInActiveWindow(CampaignDefinition campaign, LocalDateTime occurredAt) {
        LocalDateTime eventTime = occurredAt != null ? occurredAt : LocalDateTime.now();
        if (campaign.getStartTime() != null && eventTime.isBefore(campaign.getStartTime())) {
            return false;
        }
        return campaign.getEndTime() == null || !eventTime.isAfter(campaign.getEndTime());
    }
}
