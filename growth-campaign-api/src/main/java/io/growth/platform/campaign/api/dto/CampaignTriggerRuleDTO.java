package io.growth.platform.campaign.api.dto;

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

    @Min(0)
    private Integer dedupWindowSec;
}
