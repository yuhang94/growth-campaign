package io.growth.platform.campaign.service;

import io.growth.platform.campaign.api.dto.CampaignCreateRequest;
import io.growth.platform.campaign.api.dto.CampaignDTO;
import io.growth.platform.campaign.api.dto.CampaignExecutionDTO;
import io.growth.platform.campaign.api.dto.CampaignStatusUpdateRequest;
import io.growth.platform.campaign.api.dto.NormalizedBehaviorEvent;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class CampaignService {

    private final CampaignCommandService campaignCommandService;
    private final CampaignQueryService campaignQueryService;
    private final CampaignTriggerService campaignTriggerService;

    public CampaignService(CampaignCommandService campaignCommandService,
                           CampaignQueryService campaignQueryService,
                           CampaignTriggerService campaignTriggerService) {
        this.campaignCommandService = campaignCommandService;
        this.campaignQueryService = campaignQueryService;
        this.campaignTriggerService = campaignTriggerService;
    }

    public CampaignDTO create(CampaignCreateRequest request) {
        return campaignCommandService.create(request);
    }

    public CampaignDTO getById(Long id) {
        return campaignQueryService.getById(id);
    }

    public List<CampaignDTO> list() {
        return campaignQueryService.list();
    }

    public CampaignDTO updateStatus(Long id, CampaignStatusUpdateRequest request) {
        return campaignCommandService.updateStatus(id, request);
    }

    public Optional<CampaignExecutionDTO> getExecution(Long id) {
        return campaignQueryService.getExecution(id);
    }

    public List<CampaignExecutionDTO> handleNormalizedEvent(NormalizedBehaviorEvent event) {
        return campaignTriggerService.handleNormalizedEvent(event);
    }
}
