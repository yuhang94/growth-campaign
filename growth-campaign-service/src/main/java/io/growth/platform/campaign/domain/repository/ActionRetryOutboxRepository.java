package io.growth.platform.campaign.domain.repository;

import io.growth.platform.campaign.domain.model.ActionRetryOutbox;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface ActionRetryOutboxRepository {

    void insert(ActionRetryOutbox outbox);

    void update(ActionRetryOutbox outbox);

    Optional<ActionRetryOutbox> findByDispatchId(String dispatchId);

    List<ActionRetryOutbox> findDispatchable(LocalDateTime now, int limit);

    List<ActionRetryOutbox> findByExecutionId(Long executionId);
}
