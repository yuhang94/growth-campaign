package io.growth.platform.campaign.domain.model;

import io.growth.platform.campaign.api.enums.ActionExecutionStatus;
import io.growth.platform.campaign.api.enums.ActionExecutionMode;
import io.growth.platform.campaign.api.enums.CampaignActionType;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class CampaignActionExecution {

    private Long id;
    private Long executionId;
    private Long campaignId;
    private Integer stepNo;
    private CampaignActionType actionType;
    private String actionProvider;
    private ActionExecutionMode executionMode;
    private String dispatchId;
    private ActionExecutionStatus status;
    private String message;
    private LocalDateTime executedTime;
    private LocalDateTime createdTime;
}
