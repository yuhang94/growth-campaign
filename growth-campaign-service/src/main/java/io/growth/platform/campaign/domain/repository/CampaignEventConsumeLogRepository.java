package io.growth.platform.campaign.domain.repository;

import io.growth.platform.campaign.domain.model.CampaignEventConsumeLog;

import java.util.Optional;

public interface CampaignEventConsumeLogRepository {

    void insert(CampaignEventConsumeLog consumeLog);

    void update(CampaignEventConsumeLog consumeLog);

    Optional<CampaignEventConsumeLog> findBySourceTopicAndEventId(String sourceTopic, String eventId);
}
