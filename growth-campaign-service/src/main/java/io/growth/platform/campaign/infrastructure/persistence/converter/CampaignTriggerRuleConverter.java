package io.growth.platform.campaign.infrastructure.persistence.converter;

import io.growth.platform.campaign.domain.model.CampaignTriggerRule;
import io.growth.platform.campaign.infrastructure.persistence.dataobject.CampaignTriggerRuleDO;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.factory.Mappers;

@Mapper
public interface CampaignTriggerRuleConverter {

    CampaignTriggerRuleConverter INSTANCE = Mappers.getMapper(CampaignTriggerRuleConverter.class);

    @Mapping(target = "createdTime", ignore = true)
    @Mapping(target = "updatedTime", ignore = true)
    CampaignTriggerRuleDO toDataObject(CampaignTriggerRule domain);

    CampaignTriggerRule toDomain(CampaignTriggerRuleDO dataObject);
}
