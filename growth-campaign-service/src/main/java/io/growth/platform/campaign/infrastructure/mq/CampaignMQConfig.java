package io.growth.platform.campaign.infrastructure.mq;

public final class CampaignMQConfig {

    private CampaignMQConfig() {
    }

    public static final String TOPIC_PROFILE_BEHAVIOR_EVENT_NORMALIZED = "profile-behavior-event-normalized";
    public static final String TOPIC_CAMPAIGN_ACTION_EXECUTE = "campaign-action-execute";
    public static final String TOPIC_CAMPAIGN_ACTION_RESULT = "campaign-action-result";
    public static final String CONSUMER_GROUP_PROFILE_BEHAVIOR_EVENT_NORMALIZED = "campaign-profile-behavior-event-normalized-cg";
    public static final String CONSUMER_GROUP_CAMPAIGN_ACTION_EXECUTE = "campaign-action-execute-cg";
    public static final String CONSUMER_GROUP_CAMPAIGN_ACTION_RESULT = "campaign-action-result-cg";
}
