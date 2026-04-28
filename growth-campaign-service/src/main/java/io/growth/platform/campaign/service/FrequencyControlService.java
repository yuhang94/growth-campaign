package io.growth.platform.campaign.service;

import io.growth.platform.campaign.api.dto.FrequencyCheckAcquireRequest;
import io.growth.platform.campaign.api.dto.FrequencyCheckAcquireResult;
import io.growth.platform.campaign.api.enums.FrequencyFailStrategy;
import io.growth.platform.campaign.client.FrequencyControlClient;
import io.growth.platform.campaign.domain.model.CampaignDefinition;
import io.growth.platform.campaign.domain.model.CampaignExecution;
import io.growth.platform.campaign.domain.model.CampaignTriggerRule;
import io.growth.platform.common.core.result.Result;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class FrequencyControlService {

    private static final Logger log = LoggerFactory.getLogger(FrequencyControlService.class);

    private final FrequencyControlClient frequencyControlClient;
    private final CampaignMetricsRecorder metricsRecorder;

    public FrequencyControlService(FrequencyControlClient frequencyControlClient,
                                   CampaignMetricsRecorder metricsRecorder) {
        this.frequencyControlClient = frequencyControlClient;
        this.metricsRecorder = metricsRecorder;
    }

    public FrequencyCheckAcquireResult checkAndAcquire(CampaignDefinition campaign, CampaignExecution execution) {
        CampaignTriggerRule triggerRule = campaign.getTriggerRule();
        if (triggerRule == null || !Boolean.TRUE.equals(triggerRule.getFrequencyEnabled())) {
            return allow("frequency disabled");
        }

        FrequencyCheckAcquireRequest request = new FrequencyCheckAcquireRequest();
        request.setTraceId(execution.getTraceId());
        request.setCampaignId(campaign.getId());
        request.setExecutionId(execution.getId());
        request.setUserId(execution.getUserId());
        request.setIdempotentKey(buildIdempotentKey(execution));
        request.setWindowSec(resolveWindowSec(triggerRule));
        request.setLimit(resolveLimit(triggerRule));

        try {
            Result<FrequencyCheckAcquireResult> response = frequencyControlClient.checkAndAcquire(request);
            if (response == null || response.getData() == null || response.getData().getAllowed() == null) {
                return onFrequencyUnavailable(campaign, execution, "frequency response empty");
            }
            return response.getData();
        } catch (Exception ex) {
            log.warn("Frequency control unavailable: campaignId={}, executionId={}, strategy={}",
                    campaign.getId(), execution.getId(), resolveFailStrategy(triggerRule), ex);
            return onFrequencyUnavailable(campaign, execution, "frequency unavailable");
        }
    }

    private FrequencyCheckAcquireResult onFrequencyUnavailable(CampaignDefinition campaign,
                                                               CampaignExecution execution,
                                                               String reason) {
        FrequencyFailStrategy failStrategy = resolveFailStrategy(campaign.getTriggerRule());
        if (failStrategy == FrequencyFailStrategy.CLOSE) {
            metricsRecorder.increment("campaign_frequency_fail_close_total",
                    "campaignCode", campaign.getCampaignCode());
            return reject(reason + ", fail close");
        }
        metricsRecorder.increment("campaign_frequency_fail_open_total",
                "campaignCode", campaign.getCampaignCode());
        log.warn("Frequency fail-open audit: traceId={}, campaignId={}, executionId={}, userId={}, reason={}",
                execution.getTraceId(), campaign.getId(), execution.getId(), execution.getUserId(), reason);
        return allow(reason + ", fail open");
    }

    private String buildIdempotentKey(CampaignExecution execution) {
        return execution.getCampaignId() + ":" + execution.getTriggerEventId() + ":" + execution.getUserId();
    }

    private Integer resolveWindowSec(CampaignTriggerRule triggerRule) {
        if (triggerRule.getFrequencyWindowSec() != null) {
            return triggerRule.getFrequencyWindowSec();
        }
        return triggerRule.getDedupWindowSec() != null ? triggerRule.getDedupWindowSec() : 0;
    }

    private Integer resolveLimit(CampaignTriggerRule triggerRule) {
        return triggerRule.getFrequencyLimit() != null ? triggerRule.getFrequencyLimit() : 1;
    }

    private FrequencyFailStrategy resolveFailStrategy(CampaignTriggerRule triggerRule) {
        return triggerRule != null && triggerRule.getFrequencyFailStrategy() != null
                ? triggerRule.getFrequencyFailStrategy()
                : FrequencyFailStrategy.OPEN;
    }

    private FrequencyCheckAcquireResult allow(String reason) {
        FrequencyCheckAcquireResult result = new FrequencyCheckAcquireResult();
        result.setAllowed(true);
        result.setReason(reason);
        return result;
    }

    private FrequencyCheckAcquireResult reject(String reason) {
        FrequencyCheckAcquireResult result = new FrequencyCheckAcquireResult();
        result.setAllowed(false);
        result.setReason(reason);
        return result;
    }
}
