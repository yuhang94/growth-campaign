CREATE TABLE IF NOT EXISTS gp_campaign_definition (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT 'Primary key',
    campaign_code VARCHAR(64) NOT NULL COMMENT 'Campaign code',
    campaign_name VARCHAR(128) NOT NULL COMMENT 'Campaign name',
    description VARCHAR(512) NULL COMMENT 'Campaign description',
    trigger_type VARCHAR(32) NOT NULL COMMENT 'Trigger type',
    priority INT NOT NULL DEFAULT 0 COMMENT 'Priority',
    default_execution_mode VARCHAR(16) NOT NULL DEFAULT 'SYNC' COMMENT 'Default action execution mode',
    status VARCHAR(32) NOT NULL COMMENT 'Campaign status',
    start_time DATETIME NULL COMMENT 'Start time',
    end_time DATETIME NULL COMMENT 'End time',
    created_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT 'Created time',
    updated_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT 'Updated time',
    UNIQUE KEY uk_campaign_code (campaign_code),
    KEY idx_status_time (status, start_time, end_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='Campaign definition';

CREATE TABLE IF NOT EXISTS gp_campaign_trigger_rule (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT 'Primary key',
    campaign_id BIGINT NOT NULL COMMENT 'Campaign id',
    event_name VARCHAR(128) NOT NULL COMMENT 'Trigger event name',
    segment_id BIGINT NOT NULL COMMENT 'Target segment id',
    frequency_enabled TINYINT(1) NOT NULL DEFAULT 1 COMMENT 'Frequency control enabled',
    dedup_window_sec INT NOT NULL DEFAULT 0 COMMENT 'Dedup window in seconds',
    frequency_window_sec INT NOT NULL DEFAULT 0 COMMENT 'Frequency control window in seconds',
    frequency_limit INT NOT NULL DEFAULT 1 COMMENT 'Frequency control limit',
    frequency_fail_strategy VARCHAR(16) NOT NULL DEFAULT 'OPEN' COMMENT 'Frequency control fail strategy',
    created_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT 'Created time',
    updated_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT 'Updated time',
    KEY idx_campaign_id (campaign_id),
    KEY idx_event_name (event_name),
    KEY idx_event_campaign (event_name, campaign_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='Campaign trigger rule';

CREATE TABLE IF NOT EXISTS gp_campaign_action (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT 'Primary key',
    campaign_id BIGINT NOT NULL COMMENT 'Campaign id',
    step_no INT NOT NULL COMMENT 'Action step number',
    action_type VARCHAR(32) NOT NULL COMMENT 'Action type',
    action_provider VARCHAR(64) NOT NULL COMMENT 'Action provider',
    execution_mode VARCHAR(16) NOT NULL DEFAULT 'SYNC' COMMENT 'Action execution mode',
    timeout_sec INT NOT NULL DEFAULT 300 COMMENT 'Action timeout in seconds',
    max_retry_count INT NOT NULL DEFAULT 3 COMMENT 'Action max retry count',
    action_config_json JSON NULL COMMENT 'Action config json',
    created_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT 'Created time',
    updated_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT 'Updated time',
    KEY idx_campaign_step (campaign_id, step_no)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='Campaign action definition';

CREATE TABLE IF NOT EXISTS gp_campaign_execution (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT 'Primary key',
    campaign_id BIGINT NOT NULL COMMENT 'Campaign id',
    trace_id VARCHAR(64) NULL COMMENT 'Trace id',
    trigger_event_id VARCHAR(64) NOT NULL COMMENT 'Trigger event id',
    user_id VARCHAR(64) NOT NULL COMMENT 'User id',
    segment_id BIGINT NULL COMMENT 'Matched segment id',
    status VARCHAR(32) NOT NULL COMMENT 'Execution status',
    current_step_no INT NULL COMMENT 'Current action step number',
    message VARCHAR(512) NULL COMMENT 'Execution message',
    trigger_time DATETIME NOT NULL COMMENT 'Trigger time',
    finished_time DATETIME NULL COMMENT 'Finished time',
    created_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT 'Created time',
    updated_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT 'Updated time',
    UNIQUE KEY uk_campaign_event_user (campaign_id, trigger_event_id, user_id),
    KEY idx_user_time (user_id, trigger_time),
    KEY idx_campaign_time (campaign_id, trigger_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='Campaign execution';

CREATE TABLE IF NOT EXISTS gp_campaign_action_execution (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT 'Primary key',
    execution_id BIGINT NOT NULL COMMENT 'Execution id',
    campaign_id BIGINT NOT NULL COMMENT 'Campaign id',
    step_no INT NOT NULL COMMENT 'Action step number',
    action_type VARCHAR(32) NOT NULL COMMENT 'Action type',
    action_provider VARCHAR(64) NOT NULL COMMENT 'Action provider',
    execution_mode VARCHAR(16) NOT NULL DEFAULT 'SYNC' COMMENT 'Action execution mode',
    dispatch_id VARCHAR(64) NULL COMMENT 'Async dispatch id',
    status VARCHAR(32) NOT NULL COMMENT 'Action execution status',
    message VARCHAR(512) NULL COMMENT 'Execution message',
    executed_time DATETIME NOT NULL COMMENT 'Executed time',
    created_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT 'Created time',
    KEY idx_execution_id (execution_id),
    KEY idx_campaign_execution (campaign_id, execution_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='Campaign action execution';

CREATE TABLE IF NOT EXISTS gp_campaign_action_outbox (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT 'Primary key',
    dispatch_id VARCHAR(64) NOT NULL COMMENT 'Dispatch id',
    action_execution_id BIGINT NOT NULL COMMENT 'Action execution id',
    campaign_id BIGINT NOT NULL COMMENT 'Campaign id',
    execution_id BIGINT NOT NULL COMMENT 'Execution id',
    trace_id VARCHAR(64) NULL COMMENT 'Trace id',
    user_id VARCHAR(64) NOT NULL COMMENT 'User id',
    trigger_event_id VARCHAR(64) NOT NULL COMMENT 'Trigger event id',
    step_no INT NOT NULL COMMENT 'Action step number',
    execution_mode VARCHAR(16) NOT NULL DEFAULT 'ASYNC' COMMENT 'Action execution mode',
    action_type VARCHAR(32) NOT NULL COMMENT 'Action type',
    action_provider VARCHAR(64) NOT NULL COMMENT 'Action provider',
    action_config_json JSON NULL COMMENT 'Action config json',
    status VARCHAR(32) NOT NULL COMMENT 'Outbox status',
    retry_count INT NOT NULL DEFAULT 0 COMMENT 'Retry count',
    next_retry_time DATETIME NULL COMMENT 'Next retry time',
    last_error_message VARCHAR(512) NULL COMMENT 'Last error message',
    created_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT 'Created time',
    updated_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT 'Updated time',
    UNIQUE KEY uk_dispatch_id (dispatch_id),
    KEY idx_status_retry (status, next_retry_time),
    KEY idx_execution (execution_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='Campaign action outbox';

CREATE TABLE IF NOT EXISTS gp_campaign_event_consume_log (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT 'Primary key',
    source_topic VARCHAR(128) NOT NULL COMMENT 'Source topic',
    event_id VARCHAR(64) NOT NULL COMMENT 'Event id',
    event_name VARCHAR(128) NOT NULL COMMENT 'Event name',
    user_id VARCHAR(64) NOT NULL COMMENT 'User id',
    trace_id VARCHAR(64) NULL COMMENT 'Trace id',
    consume_status VARCHAR(32) NOT NULL COMMENT 'Consume status',
    expired_time DATETIME NULL COMMENT 'Expired time',
    created_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT 'Created time',
    updated_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT 'Updated time',
    UNIQUE KEY uk_source_event (source_topic, event_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='Campaign event consume log';

CREATE TABLE IF NOT EXISTS gp_campaign_trigger_audit (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT 'Primary key',
    trace_id VARCHAR(64) NULL COMMENT 'Trace id',
    event_id VARCHAR(64) NOT NULL COMMENT 'Event id',
    event_name VARCHAR(128) NOT NULL COMMENT 'Event name',
    campaign_id BIGINT NOT NULL COMMENT 'Campaign id',
    user_id VARCHAR(64) NOT NULL COMMENT 'User id',
    execution_mode VARCHAR(16) NULL COMMENT 'Execution mode summary',
    segment_match_result VARCHAR(32) NOT NULL COMMENT 'Segment match result',
    frequency_result VARCHAR(32) NOT NULL COMMENT 'Frequency result',
    final_decision VARCHAR(32) NOT NULL COMMENT 'Final decision',
    decision_reason VARCHAR(256) NULL COMMENT 'Decision reason',
    created_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT 'Created time',
    KEY idx_event_campaign (event_id, campaign_id),
    KEY idx_user_time (user_id, created_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='Campaign trigger audit';
