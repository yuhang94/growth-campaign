package io.growth.platform.campaign.service;

import io.growth.platform.campaign.api.dto.CampaignDTO;
import io.growth.platform.campaign.api.dto.CampaignExecutionDTO;
import io.growth.platform.campaign.domain.repository.CampaignDefinitionRepository;
import io.growth.platform.campaign.domain.repository.CampaignExecutionRepository;
import io.growth.platform.common.core.exception.BizException;
import io.growth.platform.common.core.exception.CommonErrorCode;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class CampaignQueryService {

    private final CampaignDefinitionRepository campaignDefinitionRepository;
    private final CampaignExecutionRepository campaignExecutionRepository;
    private final CampaignAssembler campaignAssembler;

    public CampaignQueryService(CampaignDefinitionRepository campaignDefinitionRepository,
                                CampaignExecutionRepository campaignExecutionRepository,
                                CampaignAssembler campaignAssembler) {
        this.campaignDefinitionRepository = campaignDefinitionRepository;
        this.campaignExecutionRepository = campaignExecutionRepository;
        this.campaignAssembler = campaignAssembler;
    }

    public CampaignDTO getById(Long id) {
        return campaignDefinitionRepository.findById(id)
                .map(campaignAssembler::toDTO)
                .orElseThrow(() -> new BizException(CommonErrorCode.NOT_FOUND, "活动不存在: " + id));
    }

    public List<CampaignDTO> list() {
        return campaignDefinitionRepository.findAll().stream()
                .map(campaignAssembler::toDTO)
                .toList();
    }

    public Optional<CampaignExecutionDTO> getExecution(Long id) {
        return campaignExecutionRepository.findById(id).map(campaignAssembler::toExecutionDTO);
    }
}
