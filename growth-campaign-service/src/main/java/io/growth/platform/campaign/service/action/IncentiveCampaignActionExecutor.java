package io.growth.platform.campaign.service.action;

import io.growth.platform.campaign.api.enums.ActionExecutionStatus;
import io.growth.platform.campaign.api.enums.CampaignActionType;
import io.growth.platform.campaign.domain.model.CampaignAction;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class IncentiveCampaignActionExecutor implements CampaignActionExecutor {

    private static final Logger log = LoggerFactory.getLogger(IncentiveCampaignActionExecutor.class);

    @Override
    public boolean supports(CampaignActionType actionType) {
        return actionType == CampaignActionType.GRANT_INCENTIVE;
    }

    @Override
    public ActionExecutionResult execute(CampaignAction action, Long campaignId, Long executionId, String userId, String traceId, String eventId) {
        log.info("No-op incentive action executed: campaignId={}, executionId={}, userId={}, eventId={}, provider={}",
                campaignId, executionId, userId, eventId, action.getActionProvider());
        return new ActionExecutionResult(ActionExecutionStatus.SUCCESS, "incentive action executed by no-op executor");
    }
}
