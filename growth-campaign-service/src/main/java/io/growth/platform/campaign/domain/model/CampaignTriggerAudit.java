package io.growth.platform.campaign.domain.model;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class CampaignTriggerAudit {

    private Long id;
    private String traceId;
    private String eventId;
    private String eventName;
    private Long campaignId;
    private String userId;
    private String executionMode;
    private String segmentMatchResult;
    private String frequencyResult;
    private String finalDecision;
    private String decisionReason;
    private LocalDateTime createdTime;
}
