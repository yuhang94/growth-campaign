package io.growth.platform.campaign.infrastructure.persistence.converter;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.growth.platform.campaign.api.enums.FrequencyFailStrategy;
import io.growth.platform.campaign.domain.model.CampaignTriggerRule;
import io.growth.platform.campaign.domain.model.RuleCondition;
import io.growth.platform.campaign.infrastructure.persistence.dataobject.CampaignTriggerRuleDO;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;
import org.mapstruct.factory.Mappers;

@Mapper
public interface CampaignTriggerRuleConverter {

    CampaignTriggerRuleConverter INSTANCE = Mappers.getMapper(CampaignTriggerRuleConverter.class);
    ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    @Mapping(target = "frequencyFailStrategy", source = "frequencyFailStrategy", qualifiedByName = "frequencyFailStrategyToString")
    @Mapping(target = "conditionsJson", source = "rootCondition", qualifiedByName = "rootConditionToJson")
    @Mapping(target = "createdTime", ignore = true)
    @Mapping(target = "updatedTime", ignore = true)
    CampaignTriggerRuleDO toDataObject(CampaignTriggerRule domain);

    @Mapping(target = "frequencyFailStrategy", source = "frequencyFailStrategy", qualifiedByName = "stringToFrequencyFailStrategy")
    @Mapping(target = "rootCondition", source = "conditionsJson", qualifiedByName = "jsonToRootCondition")
    CampaignTriggerRule toDomain(CampaignTriggerRuleDO dataObject);

    @Named("frequencyFailStrategyToString")
    default String frequencyFailStrategyToString(FrequencyFailStrategy strategy) {
        return strategy == null ? null : strategy.name();
    }

    @Named("stringToFrequencyFailStrategy")
    default FrequencyFailStrategy stringToFrequencyFailStrategy(String strategy) {
        return strategy == null || strategy.isBlank() ? null : FrequencyFailStrategy.valueOf(strategy);
    }

    @Named("rootConditionToJson")
    default String rootConditionToJson(RuleCondition rootCondition) {
        if (rootCondition == null) {
            return null;
        }
        try {
            return OBJECT_MAPPER.writeValueAsString(rootCondition);
        } catch (JsonProcessingException e) {
            throw new RuntimeException("Failed to serialize rule condition", e);
        }
    }

    @Named("jsonToRootCondition")
    default RuleCondition jsonToRootCondition(String json) {
        if (json == null || json.isBlank()) {
            return null;
        }
        try {
            return OBJECT_MAPPER.readValue(json, RuleCondition.class);
        } catch (JsonProcessingException e) {
            throw new RuntimeException("Failed to deserialize rule condition", e);
        }
    }
}
