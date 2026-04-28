package io.growth.platform.campaign.domain.model;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class CampaignEventConsumeLog {

    private Long id;
    private String sourceTopic;
    private String eventId;
    private String eventName;
    private String userId;
    private String traceId;
    private CampaignEventConsumeStatus consumeStatus;
    private LocalDateTime expiredTime;
    private LocalDateTime createdTime;
    private LocalDateTime updatedTime;
}
