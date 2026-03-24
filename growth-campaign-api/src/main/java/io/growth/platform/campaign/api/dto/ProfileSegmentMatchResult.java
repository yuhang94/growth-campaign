package io.growth.platform.campaign.api.dto;

import lombok.Data;

@Data
public class ProfileSegmentMatchResult {

    private Long segmentId;
    private String userId;
    private Boolean matched;
    private Long version;
    private String reason;
}
