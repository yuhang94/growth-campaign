package io.growth.platform.campaign.api.dto;

import io.growth.platform.campaign.api.enums.ActionExecutionStatus;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class CampaignActionResultEvent {

    private String dispatchId;
    private Long campaignId;
    private Long executionId;
    private Long actionExecutionId;
    private String traceId;
    private ActionExecutionStatus status;
    private String providerStatus;
    private String providerRequestId;
    private String message;
    private LocalDateTime finishedAt;
}
