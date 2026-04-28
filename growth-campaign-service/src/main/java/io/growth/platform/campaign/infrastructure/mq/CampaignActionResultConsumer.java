package io.growth.platform.campaign.infrastructure.mq;

import io.growth.platform.campaign.api.dto.CampaignActionResultEvent;
import io.growth.platform.campaign.service.CampaignExecutionService;
import org.apache.rocketmq.spring.annotation.RocketMQMessageListener;
import org.apache.rocketmq.spring.core.RocketMQListener;
import org.springframework.stereotype.Component;

@Component
@RocketMQMessageListener(
        topic = CampaignMQConfig.TOPIC_CAMPAIGN_ACTION_RESULT,
        consumerGroup = CampaignMQConfig.CONSUMER_GROUP_CAMPAIGN_ACTION_RESULT
)
public class CampaignActionResultConsumer implements RocketMQListener<CampaignActionResultEvent> {

    private final CampaignExecutionService campaignExecutionService;

    public CampaignActionResultConsumer(CampaignExecutionService campaignExecutionService) {
        this.campaignExecutionService = campaignExecutionService;
    }

    @Override
    public void onMessage(CampaignActionResultEvent message) {
        campaignExecutionService.handleActionResult(message);
    }
}
