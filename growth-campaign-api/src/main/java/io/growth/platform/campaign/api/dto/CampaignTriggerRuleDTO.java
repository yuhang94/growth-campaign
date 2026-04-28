package io.growth.platform.campaign.api.dto;

import io.growth.platform.campaign.api.enums.FrequencyFailStrategy;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class CampaignTriggerRuleDTO {

    @NotBlank
    private String eventName;

    @NotNull
    private Long segmentId;

    private RuleConditionDTO rootCondition;

    private Boolean frequencyEnabled;

    @Min(0)
    private Integer dedupWindowSec;

    @Min(0)
    private Integer frequencyWindowSec;

    @Min(1)
    private Integer frequencyLimit;

    private FrequencyFailStrategy frequencyFailStrategy;
}
