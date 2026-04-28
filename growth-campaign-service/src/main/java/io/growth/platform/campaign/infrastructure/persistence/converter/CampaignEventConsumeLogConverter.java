package io.growth.platform.campaign.infrastructure.persistence.converter;

import io.growth.platform.campaign.domain.model.CampaignEventConsumeLog;
import io.growth.platform.campaign.domain.model.CampaignEventConsumeStatus;
import io.growth.platform.campaign.infrastructure.persistence.dataobject.CampaignEventConsumeLogDO;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;
import org.mapstruct.factory.Mappers;

@Mapper
public interface CampaignEventConsumeLogConverter {

    CampaignEventConsumeLogConverter INSTANCE = Mappers.getMapper(CampaignEventConsumeLogConverter.class);

    @Mapping(target = "consumeStatus", source = "consumeStatus", qualifiedByName = "statusToString")
    CampaignEventConsumeLogDO toDataObject(CampaignEventConsumeLog domain);

    @Mapping(target = "consumeStatus", source = "consumeStatus", qualifiedByName = "stringToStatus")
    CampaignEventConsumeLog toDomain(CampaignEventConsumeLogDO dataObject);

    @Named("statusToString")
    default String statusToString(CampaignEventConsumeStatus status) {
        return status == null ? null : status.name();
    }

    @Named("stringToStatus")
    default CampaignEventConsumeStatus stringToStatus(String status) {
        return status == null || status.isBlank() ? null : CampaignEventConsumeStatus.valueOf(status);
    }
}
