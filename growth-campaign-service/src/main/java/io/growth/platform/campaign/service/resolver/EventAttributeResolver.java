package io.growth.platform.campaign.service.resolver;

import io.growth.platform.campaign.api.dto.NormalizedBehaviorEvent;
import io.growth.platform.campaign.api.enums.AttributeSource;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

@Component
public class EventAttributeResolver implements AttributeResolver {

    @Override
    public AttributeSource source() {
        return AttributeSource.EVENT;
    }

    @Override
    public Map<String, String> resolve(String userId, List<String> attributeKeys, NormalizedBehaviorEvent event) {
        return event.getProperties() != null ? event.getProperties() : Map.of();
    }
}
