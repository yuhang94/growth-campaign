package io.growth.platform.campaign.api.enums;

public enum ActionExecutionStatus {
    INIT,
    PENDING_DISPATCH,
    DISPATCHED,
    RUNNING,
    SUCCESS,
    FAIL,
    RETRYING,
    DEAD_LETTER,
    SKIPPED,
    TIMEOUT
}
