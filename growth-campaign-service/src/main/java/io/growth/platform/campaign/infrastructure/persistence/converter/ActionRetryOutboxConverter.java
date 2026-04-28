package io.growth.platform.campaign.infrastructure.persistence.converter;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.growth.platform.campaign.api.enums.ActionExecutionMode;
import io.growth.platform.campaign.api.enums.CampaignActionType;
import io.growth.platform.campaign.domain.model.ActionRetryOutbox;
import io.growth.platform.campaign.domain.model.ActionRetryOutboxStatus;
import io.growth.platform.campaign.infrastructure.persistence.dataobject.ActionRetryOutboxDO;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;
import org.mapstruct.factory.Mappers;

import java.util.Map;

@Mapper
public interface ActionRetryOutboxConverter {

    ActionRetryOutboxConverter INSTANCE = Mappers.getMapper(ActionRetryOutboxConverter.class);
    ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    @Mapping(target = "executionMode", source = "executionMode", qualifiedByName = "executionModeToString")
    @Mapping(target = "actionType", source = "actionType", qualifiedByName = "actionTypeToString")
    @Mapping(target = "actionConfigJson", source = "actionConfig", qualifiedByName = "mapToJson")
    @Mapping(target = "status", source = "status", qualifiedByName = "statusToString")
    ActionRetryOutboxDO toDataObject(ActionRetryOutbox domain);

    @Mapping(target = "executionMode", source = "executionMode", qualifiedByName = "stringToExecutionMode")
    @Mapping(target = "actionType", source = "actionType", qualifiedByName = "stringToActionType")
    @Mapping(target = "actionConfig", source = "actionConfigJson", qualifiedByName = "jsonToMap")
    @Mapping(target = "status", source = "status", qualifiedByName = "stringToStatus")
    ActionRetryOutbox toDomain(ActionRetryOutboxDO dataObject);

    @Named("executionModeToString")
    default String executionModeToString(ActionExecutionMode executionMode) {
        return executionMode == null ? null : executionMode.name();
    }

    @Named("stringToExecutionMode")
    default ActionExecutionMode stringToExecutionMode(String executionMode) {
        return executionMode == null || executionMode.isBlank() ? null : ActionExecutionMode.valueOf(executionMode);
    }

    @Named("actionTypeToString")
    default String actionTypeToString(CampaignActionType actionType) {
        return actionType == null ? null : actionType.name();
    }

    @Named("stringToActionType")
    default CampaignActionType stringToActionType(String actionType) {
        return actionType == null || actionType.isBlank() ? null : CampaignActionType.valueOf(actionType);
    }

    @Named("statusToString")
    default String statusToString(ActionRetryOutboxStatus status) {
        return status == null ? null : status.name();
    }

    @Named("stringToStatus")
    default ActionRetryOutboxStatus stringToStatus(String status) {
        return status == null || status.isBlank() ? null : ActionRetryOutboxStatus.valueOf(status);
    }

    @Named("mapToJson")
    default String mapToJson(Map<String, Object> actionConfig) {
        if (actionConfig == null || actionConfig.isEmpty()) {
            return null;
        }
        try {
            return OBJECT_MAPPER.writeValueAsString(actionConfig);
        } catch (JsonProcessingException e) {
            throw new RuntimeException("Failed to serialize action outbox config", e);
        }
    }

    @Named("jsonToMap")
    default Map<String, Object> jsonToMap(String json) {
        if (json == null || json.isBlank()) {
            return Map.of();
        }
        try {
            return OBJECT_MAPPER.readValue(json, new TypeReference<>() {
            });
        } catch (JsonProcessingException e) {
            throw new RuntimeException("Failed to deserialize action outbox config", e);
        }
    }
}
