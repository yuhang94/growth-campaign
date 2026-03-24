package io.growth.platform.campaign.api.dto;

import lombok.Data;

@Data
public class FrequencyCheckAcquireResult {

    private Boolean allowed;
    private String reason;
}
