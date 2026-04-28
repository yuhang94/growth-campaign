package io.growth.platform.campaign.domain.model;

import io.growth.platform.campaign.api.enums.ActionExecutionMode;
import io.growth.platform.campaign.api.enums.CampaignActionType;
import lombok.Data;

import java.util.Map;

@Data
public class CampaignAction {

    private Long id;
    private Long campaignId;
    private Integer stepNo;
    private CampaignActionType actionType;
    private String actionProvider;
    private ActionExecutionMode executionMode;
    private Integer timeoutSec;
    private Integer maxRetryCount;
    private Map<String, Object> actionConfig;
}
