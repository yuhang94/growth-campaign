package io.growth.platform.campaign.infrastructure.persistence.converter;

import io.growth.platform.campaign.api.enums.ExecutionStatus;
import io.growth.platform.campaign.domain.model.CampaignExecution;
import io.growth.platform.campaign.infrastructure.persistence.dataobject.CampaignExecutionDO;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;
import org.mapstruct.factory.Mappers;

@Mapper
public interface CampaignExecutionConverter {

    CampaignExecutionConverter INSTANCE = Mappers.getMapper(CampaignExecutionConverter.class);

    @Mapping(target = "status", source = "status", qualifiedByName = "statusToString")
    CampaignExecutionDO toDataObject(CampaignExecution domain);

    @Mapping(target = "status", source = "status", qualifiedByName = "stringToStatus")
    @Mapping(target = "actionExecutions", ignore = true)
    CampaignExecution toDomain(CampaignExecutionDO dataObject);

    @Named("statusToString")
    default String statusToString(ExecutionStatus status) {
        return status == null ? null : status.name();
    }

    @Named("stringToStatus")
    default ExecutionStatus stringToStatus(String status) {
        return status == null || status.isBlank() ? null : ExecutionStatus.valueOf(status);
    }
}
