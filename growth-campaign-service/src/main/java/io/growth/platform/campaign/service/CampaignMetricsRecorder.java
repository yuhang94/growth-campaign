package io.growth.platform.campaign.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.Collectors;

@Component
public class CampaignMetricsRecorder {

    private static final Logger log = LoggerFactory.getLogger(CampaignMetricsRecorder.class);

    private final ConcurrentHashMap<String, AtomicLong> counters = new ConcurrentHashMap<>();

    public void increment(String metricName, String... tagKeyValues) {
        String key = buildKey(metricName, tagKeyValues);
        long current = counters.computeIfAbsent(key, ignored -> new AtomicLong()).incrementAndGet();
        log.debug("campaign metric incremented: metric={}, tags={}, value={}",
                metricName, Arrays.toString(tagKeyValues), current);
    }

    public Map<String, Long> snapshot() {
        return counters.entrySet().stream()
                .collect(Collectors.toUnmodifiableMap(Map.Entry::getKey, entry -> entry.getValue().get()));
    }

    private String buildKey(String metricName, String... tagKeyValues) {
        if (tagKeyValues == null || tagKeyValues.length == 0) {
            return metricName;
        }
        return metricName + "|" + String.join("|", tagKeyValues);
    }
}
