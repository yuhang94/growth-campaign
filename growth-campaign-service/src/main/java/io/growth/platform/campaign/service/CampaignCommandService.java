package io.growth.platform.campaign.service;

import io.growth.platform.campaign.api.dto.CampaignCreateRequest;
import io.growth.platform.campaign.api.dto.CampaignDTO;
import io.growth.platform.campaign.api.dto.CampaignStatusUpdateRequest;
import io.growth.platform.campaign.api.enums.CampaignStatus;
import io.growth.platform.campaign.domain.model.CampaignDefinition;
import io.growth.platform.campaign.domain.repository.CampaignDefinitionRepository;
import io.growth.platform.common.core.exception.BizException;
import io.growth.platform.common.core.exception.CommonErrorCode;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
public class CampaignCommandService {

    private final CampaignDefinitionRepository campaignDefinitionRepository;
    private final CampaignAssembler campaignAssembler;

    public CampaignCommandService(CampaignDefinitionRepository campaignDefinitionRepository,
                                  CampaignAssembler campaignAssembler) {
        this.campaignDefinitionRepository = campaignDefinitionRepository;
        this.campaignAssembler = campaignAssembler;
    }

    public CampaignDTO create(CampaignCreateRequest request) {
        campaignDefinitionRepository.findByCode(request.getCampaignCode()).ifPresent(existing -> {
            throw new BizException(CommonErrorCode.PARAM_ERROR, "活动编码已存在: " + request.getCampaignCode());
        });

        CampaignDefinition campaign = campaignAssembler.toCampaignDefinition(request);
        campaign.setStatus(CampaignStatus.DRAFT);
        campaignDefinitionRepository.insert(campaign);
        return campaignAssembler.toDTO(campaign);
    }

    public CampaignDTO updateStatus(Long id, CampaignStatusUpdateRequest request) {
        CampaignDefinition campaign = campaignDefinitionRepository.findById(id)
                .orElseThrow(() -> new BizException(CommonErrorCode.NOT_FOUND, "活动不存在: " + id));
        campaign.setStatus(request.getStatus());
        campaign.setUpdatedTime(LocalDateTime.now());
        campaignDefinitionRepository.update(campaign);
        return campaignAssembler.toDTO(campaign);
    }
}
