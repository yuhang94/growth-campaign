package io.growth.platform.campaign.client;

import io.growth.platform.campaign.api.dto.ProfileSegmentMatchRequest;
import io.growth.platform.campaign.api.dto.ProfileSegmentMatchResult;
import io.growth.platform.common.core.result.Result;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

@FeignClient(name = "growth-profile", url = "${feign.client.profile.url:http://localhost:8082}", path = "/api/v1/profile/segments")
public interface ProfileSegmentClient {

    @PostMapping("/match")
    Result<ProfileSegmentMatchResult> match(@RequestBody ProfileSegmentMatchRequest request);
}
