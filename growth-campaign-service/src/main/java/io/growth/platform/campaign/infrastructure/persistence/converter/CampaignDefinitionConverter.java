package io.growth.platform.campaign.infrastructure.persistence.converter;

import io.growth.platform.campaign.api.enums.ActionExecutionMode;
import io.growth.platform.campaign.api.enums.CampaignStatus;
import io.growth.platform.campaign.api.enums.TriggerType;
import io.growth.platform.campaign.domain.model.CampaignDefinition;
import io.growth.platform.campaign.infrastructure.persistence.dataobject.CampaignDefinitionDO;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;
import org.mapstruct.factory.Mappers;

@Mapper
public interface CampaignDefinitionConverter {

    CampaignDefinitionConverter INSTANCE = Mappers.getMapper(CampaignDefinitionConverter.class);

    @Mapping(target = "triggerType", source = "triggerType", qualifiedByName = "triggerTypeToString")
    @Mapping(target = "defaultExecutionMode", source = "defaultExecutionMode", qualifiedByName = "executionModeToString")
    @Mapping(target = "status", source = "status", qualifiedByName = "statusToString")
    CampaignDefinitionDO toDataObject(CampaignDefinition domain);

    @Mapping(target = "triggerType", source = "triggerType", qualifiedByName = "stringToTriggerType")
    @Mapping(target = "defaultExecutionMode", source = "defaultExecutionMode", qualifiedByName = "stringToExecutionMode")
    @Mapping(target = "status", source = "status", qualifiedByName = "stringToStatus")
    @Mapping(target = "triggerRule", ignore = true)
    @Mapping(target = "actions", ignore = true)
    CampaignDefinition toDomain(CampaignDefinitionDO dataObject);

    @Named("triggerTypeToString")
    default String triggerTypeToString(TriggerType triggerType) {
        return triggerType == null ? null : triggerType.name();
    }

    @Named("stringToTriggerType")
    default TriggerType stringToTriggerType(String triggerType) {
        return triggerType == null || triggerType.isBlank() ? null : TriggerType.valueOf(triggerType);
    }

    @Named("executionModeToString")
    default String executionModeToString(ActionExecutionMode executionMode) {
        return executionMode == null ? null : executionMode.name();
    }

    @Named("stringToExecutionMode")
    default ActionExecutionMode stringToExecutionMode(String executionMode) {
        return executionMode == null || executionMode.isBlank() ? null : ActionExecutionMode.valueOf(executionMode);
    }

    @Named("statusToString")
    default String statusToString(CampaignStatus status) {
        return status == null ? null : status.name();
    }

    @Named("stringToStatus")
    default CampaignStatus stringToStatus(String status) {
        return status == null || status.isBlank() ? null : CampaignStatus.valueOf(status);
    }
}
