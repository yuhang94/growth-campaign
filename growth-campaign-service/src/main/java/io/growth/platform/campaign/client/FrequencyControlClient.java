package io.growth.platform.campaign.client;

import io.growth.platform.campaign.api.dto.FrequencyCheckAcquireRequest;
import io.growth.platform.campaign.api.dto.FrequencyCheckAcquireResult;
import io.growth.platform.common.core.result.Result;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

@FeignClient(name = "growth-frequency", url = "${feign.client.frequency.url:http://localhost:8083}", path = "/api/v1/frequency")
public interface FrequencyControlClient {

    @PostMapping("/check-and-acquire")
    Result<FrequencyCheckAcquireResult> checkAndAcquire(@RequestBody FrequencyCheckAcquireRequest request);
}
