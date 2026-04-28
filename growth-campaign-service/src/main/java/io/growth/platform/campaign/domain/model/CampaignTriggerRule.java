package io.growth.platform.campaign.domain.model;

import io.growth.platform.campaign.api.enums.FrequencyFailStrategy;
import lombok.Data;

@Data
public class CampaignTriggerRule {

    private Long id;
    private Long campaignId;
    private String eventName;
    private Long segmentId;
    private RuleCondition rootCondition;
    private Boolean frequencyEnabled;
    private Integer dedupWindowSec;
    private Integer frequencyWindowSec;
    private Integer frequencyLimit;
    private FrequencyFailStrategy frequencyFailStrategy;
}
