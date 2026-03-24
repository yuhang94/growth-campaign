package io.growth.platform.campaign.service.action;

import io.growth.platform.campaign.api.enums.CampaignActionType;
import io.growth.platform.campaign.domain.model.CampaignAction;

public interface CampaignActionExecutor {

    boolean supports(CampaignActionType actionType);

    ActionExecutionResult execute(CampaignAction action, Long campaignId, Long executionId, String userId, String traceId, String eventId);
}
