package io.growth.platform.campaign.api.dto;

import io.growth.platform.campaign.api.enums.ActionExecutionMode;
import io.growth.platform.campaign.api.enums.TriggerType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
public class CampaignCreateRequest {

    @NotBlank
    private String campaignCode;

    @NotBlank
    private String campaignName;

    private String description;

    @NotNull
    private TriggerType triggerType;

    private Integer priority;

    private ActionExecutionMode defaultExecutionMode;

    private LocalDateTime startTime;

    private LocalDateTime endTime;

    @Valid
    @NotNull
    private CampaignTriggerRuleDTO triggerRule;

    @Valid
    @NotEmpty
    private List<CampaignActionDTO> actions;
}
