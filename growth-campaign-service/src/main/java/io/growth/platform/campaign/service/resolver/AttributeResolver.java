package io.growth.platform.campaign.service.resolver;

import io.growth.platform.campaign.api.dto.NormalizedBehaviorEvent;
import io.growth.platform.campaign.api.enums.AttributeSource;

import java.util.List;
import java.util.Map;

public interface AttributeResolver {

    AttributeSource source();

    Map<String, String> resolve(String userId, List<String> attributeKeys, NormalizedBehaviorEvent event);
}
