package io.growth.platform.campaign.infrastructure.persistence.dataobject;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("gp_campaign_trigger_audit")
public class CampaignTriggerAuditDO {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String traceId;
    private String eventId;
    private String eventName;
    private Long campaignId;
    private String userId;
    private String executionMode;
    private String segmentMatchResult;
    private String frequencyResult;
    private String finalDecision;
    private String decisionReason;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdTime;
}
