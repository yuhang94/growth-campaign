package io.growth.platform.campaign.api.dto;

import io.growth.platform.campaign.api.enums.ExecutionStatus;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
public class CampaignExecutionDTO {

    private Long id;
    private Long campaignId;
    private String traceId;
    private String triggerEventId;
    private String userId;
    private Long segmentId;
    private ExecutionStatus status;
    private Integer currentStepNo;
    private String message;
    private LocalDateTime triggerTime;
    private LocalDateTime finishedTime;
    private List<CampaignActionExecutionDTO> actionExecutions;
}
