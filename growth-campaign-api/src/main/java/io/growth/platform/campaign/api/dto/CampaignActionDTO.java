package io.growth.platform.campaign.api.dto;

import io.growth.platform.campaign.api.enums.CampaignActionType;
import io.growth.platform.campaign.api.enums.ActionExecutionMode;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.Map;

@Data
public class CampaignActionDTO {

    @NotNull
    private Integer stepNo;

    @NotNull
    private CampaignActionType actionType;

    @NotBlank
    private String actionProvider;

    private ActionExecutionMode executionMode;

    private Integer timeoutSec;

    private Integer maxRetryCount;

    @NotNull
    private Map<String, Object> actionConfig;
}
