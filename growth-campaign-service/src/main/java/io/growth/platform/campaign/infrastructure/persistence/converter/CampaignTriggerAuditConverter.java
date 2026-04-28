package io.growth.platform.campaign.infrastructure.persistence.converter;

import io.growth.platform.campaign.domain.model.CampaignTriggerAudit;
import io.growth.platform.campaign.infrastructure.persistence.dataobject.CampaignTriggerAuditDO;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;

@Mapper
public interface CampaignTriggerAuditConverter {

    CampaignTriggerAuditConverter INSTANCE = Mappers.getMapper(CampaignTriggerAuditConverter.class);

    CampaignTriggerAuditDO toDataObject(CampaignTriggerAudit domain);

    CampaignTriggerAudit toDomain(CampaignTriggerAuditDO dataObject);
}
