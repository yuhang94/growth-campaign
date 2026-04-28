package io.growth.platform.campaign.service;

import io.growth.platform.campaign.api.dto.NormalizedBehaviorEvent;
import io.growth.platform.campaign.domain.model.CampaignEventConsumeLog;
import io.growth.platform.campaign.domain.model.CampaignEventConsumeStatus;
import io.growth.platform.campaign.domain.repository.CampaignEventConsumeLogRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
public class CampaignEventConsumeService {

    private final CampaignEventConsumeLogRepository consumeLogRepository;
    private final CampaignMetricsRecorder metricsRecorder;

    public CampaignEventConsumeService(CampaignEventConsumeLogRepository consumeLogRepository,
                                       CampaignMetricsRecorder metricsRecorder) {
        this.consumeLogRepository = consumeLogRepository;
        this.metricsRecorder = metricsRecorder;
    }

    @Transactional
    public boolean beginConsume(String sourceTopic, NormalizedBehaviorEvent event) {
        CampaignEventConsumeLog existing = consumeLogRepository.findBySourceTopicAndEventId(sourceTopic, event.getEventId())
                .orElse(null);
        if (existing == null) {
            CampaignEventConsumeLog consumeLog = new CampaignEventConsumeLog();
            consumeLog.setSourceTopic(sourceTopic);
            consumeLog.setEventId(event.getEventId());
            consumeLog.setEventName(event.getEventName());
            consumeLog.setUserId(event.getUserId());
            consumeLog.setTraceId(event.getTraceId());
            consumeLog.setConsumeStatus(CampaignEventConsumeStatus.PROCESSING);
            consumeLog.setExpiredTime(resolveExpiredTime(event));
            consumeLog.setCreatedTime(LocalDateTime.now());
            consumeLog.setUpdatedTime(consumeLog.getCreatedTime());
            consumeLogRepository.insert(consumeLog);
            return true;
        }
        if (existing.getConsumeStatus() == CampaignEventConsumeStatus.FAIL) {
            existing.setConsumeStatus(CampaignEventConsumeStatus.PROCESSING);
            existing.setExpiredTime(resolveExpiredTime(event));
            existing.setUpdatedTime(LocalDateTime.now());
            consumeLogRepository.update(existing);
            return true;
        }
        metricsRecorder.increment("campaign_trigger_event_duplicate_total",
                "eventName", safe(event.getEventName()));
        return false;
    }

    @Transactional
    public void markDone(String sourceTopic, String eventId) {
        consumeLogRepository.findBySourceTopicAndEventId(sourceTopic, eventId).ifPresent(consumeLog -> {
            consumeLog.setConsumeStatus(CampaignEventConsumeStatus.DONE);
            consumeLog.setUpdatedTime(LocalDateTime.now());
            consumeLogRepository.update(consumeLog);
        });
    }

    @Transactional
    public void markFail(String sourceTopic, String eventId) {
        consumeLogRepository.findBySourceTopicAndEventId(sourceTopic, eventId).ifPresent(consumeLog -> {
            consumeLog.setConsumeStatus(CampaignEventConsumeStatus.FAIL);
            consumeLog.setUpdatedTime(LocalDateTime.now());
            consumeLogRepository.update(consumeLog);
        });
    }

    private LocalDateTime resolveExpiredTime(NormalizedBehaviorEvent event) {
        LocalDateTime occurredAt = event.getOccurredAt() != null ? event.getOccurredAt() : LocalDateTime.now();
        return occurredAt.plusDays(1);
    }

    private String safe(String value) {
        return value != null ? value : "unknown";
    }
}
