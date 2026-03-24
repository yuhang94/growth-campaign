package io.growth.platform.campaign.infrastructure.store;

import io.growth.platform.campaign.api.enums.CampaignStatus;
import io.growth.platform.campaign.domain.model.CampaignDefinition;
import io.growth.platform.campaign.domain.model.CampaignExecution;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

@Component
public class InMemoryCampaignStore {

    private final AtomicLong campaignIdGenerator = new AtomicLong(1);
    private final AtomicLong executionIdGenerator = new AtomicLong(1);
    private final AtomicLong actionExecutionIdGenerator = new AtomicLong(1);

    private final Map<Long, CampaignDefinition> campaigns = new ConcurrentHashMap<>();
    private final Map<String, Long> campaignCodeIndex = new ConcurrentHashMap<>();
    private final Map<Long, CampaignExecution> executions = new ConcurrentHashMap<>();
    private final Map<String, Long> executionKeyIndex = new ConcurrentHashMap<>();

    public long nextCampaignId() {
        return campaignIdGenerator.getAndIncrement();
    }

    public long nextExecutionId() {
        return executionIdGenerator.getAndIncrement();
    }

    public long nextActionExecutionId() {
        return actionExecutionIdGenerator.getAndIncrement();
    }

    public void saveCampaign(CampaignDefinition campaign) {
        campaigns.put(campaign.getId(), campaign);
        campaignCodeIndex.put(campaign.getCampaignCode(), campaign.getId());
    }

    public Optional<CampaignDefinition> findCampaignById(Long id) {
        return Optional.ofNullable(campaigns.get(id));
    }

    public Optional<CampaignDefinition> findCampaignByCode(String campaignCode) {
        Long id = campaignCodeIndex.get(campaignCode);
        return id == null ? Optional.empty() : findCampaignById(id);
    }

    public List<CampaignDefinition> listCampaigns() {
        return campaigns.values().stream()
                .sorted(Comparator.comparing(CampaignDefinition::getId).reversed())
                .toList();
    }

    public List<CampaignDefinition> findOnlineEventCampaigns(String eventName) {
        List<CampaignDefinition> result = new ArrayList<>();
        for (CampaignDefinition campaign : campaigns.values()) {
            if (campaign.getStatus() == CampaignStatus.ONLINE
                    && campaign.getTriggerRule() != null
                    && eventName.equals(campaign.getTriggerRule().getEventName())) {
                result.add(campaign);
            }
        }
        result.sort(Comparator.comparing(CampaignDefinition::getPriority, Comparator.nullsLast(Integer::compareTo)).reversed()
                .thenComparing(CampaignDefinition::getId));
        return result;
    }

    public void saveExecution(CampaignExecution execution) {
        executions.put(execution.getId(), execution);
        executionKeyIndex.put(executionKey(execution.getCampaignId(), execution.getTriggerEventId(), execution.getUserId()), execution.getId());
    }

    public Optional<CampaignExecution> findExecutionById(Long id) {
        return Optional.ofNullable(executions.get(id));
    }

    public Optional<CampaignExecution> findExecutionByKey(Long campaignId, String triggerEventId, String userId) {
        Long id = executionKeyIndex.get(executionKey(campaignId, triggerEventId, userId));
        return id == null ? Optional.empty() : findExecutionById(id);
    }

    private String executionKey(Long campaignId, String triggerEventId, String userId) {
        return campaignId + ":" + triggerEventId + ":" + userId;
    }
}
