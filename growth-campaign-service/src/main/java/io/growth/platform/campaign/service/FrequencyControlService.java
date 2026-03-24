package io.growth.platform.campaign.service;

import io.growth.platform.campaign.api.dto.FrequencyCheckAcquireRequest;
import io.growth.platform.campaign.api.dto.FrequencyCheckAcquireResult;
import io.growth.platform.campaign.client.FrequencyControlClient;
import io.growth.platform.campaign.domain.model.CampaignDefinition;
import io.growth.platform.campaign.domain.model.CampaignExecution;
import io.growth.platform.common.core.result.Result;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class FrequencyControlService {

    private static final Logger log = LoggerFactory.getLogger(FrequencyControlService.class);

    private final FrequencyControlClient frequencyControlClient;

    public FrequencyControlService(FrequencyControlClient frequencyControlClient) {
        this.frequencyControlClient = frequencyControlClient;
    }

    public FrequencyCheckAcquireResult checkAndAcquire(CampaignDefinition campaign, CampaignExecution execution) {
        FrequencyCheckAcquireRequest request = new FrequencyCheckAcquireRequest();
        request.setTraceId(execution.getTraceId());
        request.setCampaignId(campaign.getId());
        request.setExecutionId(execution.getId());
        request.setUserId(execution.getUserId());
        request.setIdempotentKey(buildIdempotentKey(execution));
        request.setWindowSec(campaign.getTriggerRule() != null ? campaign.getTriggerRule().getDedupWindowSec() : 0);

        try {
            Result<FrequencyCheckAcquireResult> response = frequencyControlClient.checkAndAcquire(request);
            if (response == null || response.getData() == null || response.getData().getAllowed() == null) {
                return allow("frequency response empty, fail open");
            }
            return response.getData();
        } catch (Exception ex) {
            log.warn("Frequency control unavailable, fail open: campaignId={}, executionId={}",
                    campaign.getId(), execution.getId(), ex);
            return allow("frequency unavailable, fail open");
        }
    }

    private String buildIdempotentKey(CampaignExecution execution) {
        return execution.getCampaignId() + ":" + execution.getTriggerEventId() + ":" + execution.getUserId();
    }

    private FrequencyCheckAcquireResult allow(String reason) {
        FrequencyCheckAcquireResult result = new FrequencyCheckAcquireResult();
        result.setAllowed(true);
        result.setReason(reason);
        return result;
    }
}
