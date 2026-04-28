package io.growth.platform.campaign.client;

import io.growth.platform.campaign.api.dto.ProfileAttributeQueryRequest;
import io.growth.platform.campaign.api.dto.ProfileAttributeQueryResult;
import io.growth.platform.common.core.result.Result;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

@FeignClient(name = "growth-profile-attribute", url = "${feign.client.profile.url:http://localhost:8082}", path = "/api/v1/profile/attributes")
public interface ProfileAttributeClient {

    @PostMapping("/query")
    Result<ProfileAttributeQueryResult> queryAttributes(@RequestBody ProfileAttributeQueryRequest request);
}