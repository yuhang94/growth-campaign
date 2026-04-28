package io.growth.platform.campaign.api.dto;

import lombok.Data;

@Data
public class FrequencyCheckAcquireRequest {

    private String traceId;
    private Long campaignId;
    private Long executionId;
    private String userId;
    private String idempotentKey;
    private Integer windowSec;
    private Integer limit;
}
