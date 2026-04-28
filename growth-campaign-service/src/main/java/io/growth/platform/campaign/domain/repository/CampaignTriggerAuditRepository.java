package io.growth.platform.campaign.domain.repository;

import io.growth.platform.campaign.domain.model.CampaignTriggerAudit;

public interface CampaignTriggerAuditRepository {

    void insert(CampaignTriggerAudit audit);
}
