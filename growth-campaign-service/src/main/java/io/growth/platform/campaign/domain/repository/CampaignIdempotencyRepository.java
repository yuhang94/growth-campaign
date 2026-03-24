package io.growth.platform.campaign.domain.repository;

public interface CampaignIdempotencyRepository {

    boolean acquireExecution(Long campaignId, String triggerEventId, String userId);
}
