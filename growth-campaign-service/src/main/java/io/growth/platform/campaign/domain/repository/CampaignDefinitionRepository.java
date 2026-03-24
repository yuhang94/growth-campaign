package io.growth.platform.campaign.domain.repository;

import io.growth.platform.campaign.domain.model.CampaignDefinition;

import java.util.List;
import java.util.Optional;

public interface CampaignDefinitionRepository {

    void insert(CampaignDefinition campaign);

    void update(CampaignDefinition campaign);

    Optional<CampaignDefinition> findById(Long id);

    Optional<CampaignDefinition> findByCode(String campaignCode);

    List<CampaignDefinition> findOnlineByEventName(String eventName);

    List<CampaignDefinition> findAll();
}
