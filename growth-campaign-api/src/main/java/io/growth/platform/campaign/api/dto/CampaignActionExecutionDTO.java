package io.growth.platform.campaign.api.dto;

import io.growth.platform.campaign.api.enums.ActionExecutionStatus;
import io.growth.platform.campaign.api.enums.CampaignActionType;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class CampaignActionExecutionDTO {

    private Long id;
    private CampaignActionType actionType;
    private String actionProvider;
    private ActionExecutionStatus status;
    private String message;
    private LocalDateTime executedTime;
}
