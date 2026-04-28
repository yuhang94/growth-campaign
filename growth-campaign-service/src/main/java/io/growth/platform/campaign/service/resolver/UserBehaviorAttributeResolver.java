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

/**
 * 用户行为属性解析器。
 * 行为属性（如近30天购买次数）以预聚合 Tag 形式存储于 growth-profile tag store，
 * 与用户属性共用同一查询接口，仅在语义上进行区分（UI 分类 / 算子校验）。
 */
@Component
public class UserBehaviorAttributeResolver implements AttributeResolver {

    private static final Logger log = LoggerFactory.getLogger(UserBehaviorAttributeResolver.class);

    private final ProfileAttributeClient profileAttributeClient;

    public UserBehaviorAttributeResolver(ProfileAttributeClient profileAttributeClient) {
        this.profileAttributeClient = profileAttributeClient;
    }

    @Override
    public AttributeSource source() {
        return AttributeSource.USER_BEHAVIOR;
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
            log.warn("Failed to fetch behavior attributes for userId={}: {}", userId, e.getMessage());
        }
        return Map.of();
    }
}
