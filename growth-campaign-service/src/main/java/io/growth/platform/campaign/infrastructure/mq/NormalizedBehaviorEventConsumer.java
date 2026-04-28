package io.growth.platform.campaign.infrastructure.mq;

import io.growth.platform.campaign.api.dto.NormalizedBehaviorEvent;
import io.growth.platform.campaign.service.CampaignTriggerService;
import org.apache.rocketmq.spring.annotation.RocketMQMessageListener;
import org.apache.rocketmq.spring.core.RocketMQListener;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
@RocketMQMessageListener(
        topic = CampaignMQConfig.TOPIC_PROFILE_BEHAVIOR_EVENT_NORMALIZED,
        consumerGroup = CampaignMQConfig.CONSUMER_GROUP_PROFILE_BEHAVIOR_EVENT_NORMALIZED
)
public class NormalizedBehaviorEventConsumer implements RocketMQListener<NormalizedBehaviorEvent> {

    private static final Logger log = LoggerFactory.getLogger(NormalizedBehaviorEventConsumer.class);

    private final CampaignTriggerService campaignTriggerService;

    public NormalizedBehaviorEventConsumer(CampaignTriggerService campaignTriggerService) {
        this.campaignTriggerService = campaignTriggerService;
    }

    @Override
    public void onMessage(NormalizedBehaviorEvent message) {
        log.info("Received normalized behavior event: eventId={}, eventName={}, userId={}",
                message.getEventId(), message.getEventName(), message.getUserId());
        campaignTriggerService.handleNormalizedEvent(
                CampaignMQConfig.TOPIC_PROFILE_BEHAVIOR_EVENT_NORMALIZED,
                message
        );
    }
}
