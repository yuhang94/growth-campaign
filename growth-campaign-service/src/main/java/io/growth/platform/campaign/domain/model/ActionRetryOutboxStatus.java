package io.growth.platform.campaign.domain.model;

public enum ActionRetryOutboxStatus {
    PENDING,
    DISPATCHED,
    SUCCESS,
    FAIL,
    DEAD_LETTER
}
