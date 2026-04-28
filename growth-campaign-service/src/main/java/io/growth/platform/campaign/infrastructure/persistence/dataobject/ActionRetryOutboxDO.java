package io.growth.platform.campaign.infrastructure.persistence.dataobject;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("gp_campaign_action_outbox")
public class ActionRetryOutboxDO {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String dispatchId;
    private Long actionExecutionId;
    private Long campaignId;
    private Long executionId;
    private String traceId;
    private String userId;
    private String triggerEventId;
    private Integer stepNo;
    private String executionMode;
    private String actionType;
    private String actionProvider;
    private String actionConfigJson;
    private String status;
    private Integer retryCount;
    private LocalDateTime nextRetryTime;
    private String lastErrorMessage;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedTime;
}
