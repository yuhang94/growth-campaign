package io.growth.platform.campaign.infrastructure.persistence.converter;

import io.growth.platform.campaign.api.enums.ActionExecutionStatus;
import io.growth.platform.campaign.api.enums.ActionExecutionMode;
import io.growth.platform.campaign.api.enums.CampaignActionType;
import io.growth.platform.campaign.domain.model.CampaignActionExecution;
import io.growth.platform.campaign.infrastructure.persistence.dataobject.CampaignActionExecutionDO;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;
import org.mapstruct.factory.Mappers;

@Mapper
public interface CampaignActionExecutionConverter {

    CampaignActionExecutionConverter INSTANCE = Mappers.getMapper(CampaignActionExecutionConverter.class);

    @Mapping(target = "actionType", source = "actionType", qualifiedByName = "actionTypeToString")
    @Mapping(target = "executionMode", source = "executionMode", qualifiedByName = "executionModeToString")
    @Mapping(target = "status", source = "status", qualifiedByName = "statusToString")
    CampaignActionExecutionDO toDataObject(CampaignActionExecution domain);

    @Mapping(target = "actionType", source = "actionType", qualifiedByName = "stringToActionType")
    @Mapping(target = "executionMode", source = "executionMode", qualifiedByName = "stringToExecutionMode")
    @Mapping(target = "status", source = "status", qualifiedByName = "stringToStatus")
    CampaignActionExecution toDomain(CampaignActionExecutionDO dataObject);

    @Named("actionTypeToString")
    default String actionTypeToString(CampaignActionType actionType) {
        return actionType == null ? null : actionType.name();
    }

    @Named("stringToActionType")
    default CampaignActionType stringToActionType(String actionType) {
        return actionType == null || actionType.isBlank() ? null : CampaignActionType.valueOf(actionType);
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
    default String statusToString(ActionExecutionStatus status) {
        return status == null ? null : status.name();
    }

    @Named("stringToStatus")
    default ActionExecutionStatus stringToStatus(String status) {
        return status == null || status.isBlank() ? null : ActionExecutionStatus.valueOf(status);
    }
}
