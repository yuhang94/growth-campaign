package io.growth.platform.campaign.api.dto;

import io.growth.platform.campaign.api.enums.ActionExecutionMode;
import io.growth.platform.campaign.api.enums.CampaignStatus;
import io.growth.platform.campaign.api.enums.TriggerType;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
public class CampaignDTO {

    private Long id;
    private String campaignCode;
    private String campaignName;
    private String description;
    private TriggerType triggerType;
    private Integer priority;
    private ActionExecutionMode defaultExecutionMode;
    private CampaignStatus status;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private CampaignTriggerRuleDTO triggerRule;
    private List<CampaignActionDTO> actions;
    private LocalDateTime createdTime;
    private LocalDateTime updatedTime;
}
