package io.growth.platform.campaign.domain.model;

import lombok.Data;

@Data
public class CampaignTriggerRule {

    private Long id;
    private Long campaignId;
    private String eventName;
    private Long segmentId;
    private Integer dedupWindowSec;
}
