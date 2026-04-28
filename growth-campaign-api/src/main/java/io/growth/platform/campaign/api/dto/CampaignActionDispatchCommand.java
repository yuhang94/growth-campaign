package io.growth.platform.campaign.api.dto;

import io.growth.platform.campaign.api.enums.ActionExecutionMode;
import io.growth.platform.campaign.api.enums.CampaignActionType;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.Map;

@Data
public class CampaignActionDispatchCommand {

    private String dispatchId;
    private Long campaignId;
    private Long executionId;
    private Long actionExecutionId;
    private String traceId;
    private String userId;
    private String triggerEventId;
    private Integer stepNo;
    private ActionExecutionMode executionMode;
    private CampaignActionType actionType;
    private String actionProvider;
    private Map<String, Object> actionConfig;
    private LocalDateTime occurredAt;
}
