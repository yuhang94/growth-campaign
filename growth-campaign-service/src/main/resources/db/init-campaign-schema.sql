CREATE TABLE IF NOT EXISTS gp_campaign_definition (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT 'Primary key',
    campaign_code VARCHAR(64) NOT NULL COMMENT 'Campaign code',
    campaign_name VARCHAR(128) NOT NULL COMMENT 'Campaign name',
    description VARCHAR(512) NULL COMMENT 'Campaign description',
    trigger_type VARCHAR(32) NOT NULL COMMENT 'Trigger type',
    priority INT NOT NULL DEFAULT 0 COMMENT 'Priority',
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
    dedup_window_sec INT NOT NULL DEFAULT 0 COMMENT 'Dedup window in seconds',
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
    status VARCHAR(32) NOT NULL COMMENT 'Action execution status',
    message VARCHAR(512) NULL COMMENT 'Execution message',
    executed_time DATETIME NOT NULL COMMENT 'Executed time',
    created_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT 'Created time',
    KEY idx_execution_id (execution_id),
    KEY idx_campaign_execution (campaign_id, execution_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='Campaign action execution';
