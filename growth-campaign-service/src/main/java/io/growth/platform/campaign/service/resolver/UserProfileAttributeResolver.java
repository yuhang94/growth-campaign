package io.growth.platform.campaign.service.resolver;

import io.growth.platform.campaign.api.dto.NormalizedBehaviorEvent;
import io.growth.platform.campaign.api.dto.ProfileAttributeQueryRequest;
import io.growth.platform.campaign.api.dto.ProfileAttributeQueryResult;
import io.growth.platform.campaign.api.enums.AttributeSource;
import io.growth.platform.campaign.client.ProfileAttributeClient;
import io.growth.platform.common.core.result.Result;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

@Component
public class UserProfileAttributeResolver implements AttributeResolver {

    private static final Logger log = LoggerFactory.getLogger(UserProfileAttributeResolver.class);

    private final ProfileAttributeClient profileAttributeClient;

    public UserProfileAttributeResolver(ProfileAttributeClient profileAttributeClient) {
        this.profileAttributeClient = profileAttributeClient;
    }

    @Override
    public AttributeSource source() {
        return AttributeSource.USER_PROFILE;
    }

    @Override
    public Map<String, String> resolve(String userId, List<String> attributeKeys, NormalizedBehaviorEvent event) {
        ProfileAttributeQueryRequest request = new ProfileAttributeQueryRequest();
        request.setUserId(userId);
        request.setContextTime(event.getOccurredAt());
        request.setAttributeKeys(attributeKeys);
        try {
            Result<ProfileAttributeQueryResult> response = profileAttributeClient.queryAttributes(request);
            if (response != null && response.getData() != null && response.getData().getAttributes() != null) {
                return response.getData().getAttributes();
            }
        } catch (Exception e) {
            log.warn("Failed to fetch profile attributes for userId={}: {}", userId, e.getMessage());
        }
        return Map.of();
    }
}
