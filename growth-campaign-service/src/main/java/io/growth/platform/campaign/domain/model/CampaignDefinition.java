package io.growth.platform.campaign.domain.model;

import io.growth.platform.campaign.api.enums.CampaignStatus;
import io.growth.platform.campaign.api.enums.TriggerType;
import io.growth.platform.campaign.api.enums.ActionExecutionMode;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
public class CampaignDefinition {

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
    private CampaignTriggerRule triggerRule;
    private List<CampaignAction> actions;
    private LocalDateTime createdTime;
    private LocalDateTime updatedTime;
}
