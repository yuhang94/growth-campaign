package io.growth.platform.campaign.domain.model;

import io.growth.platform.campaign.api.enums.CampaignActionType;
import io.growth.platform.campaign.api.enums.ActionExecutionMode;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.Map;

@Data
public class ActionRetryOutbox {

    private Long id;
    private String dispatchId;
    private Long actionExecutionId;
    private Long campaignId;
    private Long executionId;
    private String traceId;
    private String userId;
    private String triggerEventId;
    private Integer stepNo;
    private ActionExecutionMode executionMode;
    private CampaignActionType actionType;
    private String actionProvider;
    private Map<String, Object> actionConfig;
    private ActionRetryOutboxStatus status;
    private Integer retryCount;
    private LocalDateTime nextRetryTime;
    private String lastErrorMessage;
    private LocalDateTime createdTime;
    private LocalDateTime updatedTime;
}
