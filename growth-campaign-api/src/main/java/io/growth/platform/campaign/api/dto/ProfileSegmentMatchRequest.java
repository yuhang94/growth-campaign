package io.growth.platform.campaign.api.dto;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class ProfileSegmentMatchRequest {

    private Long segmentId;
    private String userId;
    private LocalDateTime contextTime;
}
