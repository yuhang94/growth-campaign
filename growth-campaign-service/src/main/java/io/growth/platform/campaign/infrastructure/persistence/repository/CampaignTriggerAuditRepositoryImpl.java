package io.growth.platform.campaign.infrastructure.persistence.repository;

import io.growth.platform.campaign.domain.model.CampaignTriggerAudit;
import io.growth.platform.campaign.domain.repository.CampaignTriggerAuditRepository;
import io.growth.platform.campaign.infrastructure.persistence.converter.CampaignTriggerAuditConverter;
import io.growth.platform.campaign.infrastructure.persistence.mapper.CampaignTriggerAuditMapper;
import org.springframework.stereotype.Repository;

@Repository
public class CampaignTriggerAuditRepositoryImpl implements CampaignTriggerAuditRepository {

    private final CampaignTriggerAuditMapper mapper;
    private final CampaignTriggerAuditConverter converter = CampaignTriggerAuditConverter.INSTANCE;

    public CampaignTriggerAuditRepositoryImpl(CampaignTriggerAuditMapper mapper) {
        this.mapper = mapper;
    }

    @Override
    public void insert(CampaignTriggerAudit audit) {
        mapper.insert(converter.toDataObject(audit));
    }
}
