package io.growth.platform.campaign.infrastructure.persistence.dataobject;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("gp_campaign_execution")
public class CampaignExecutionDO {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long campaignId;
    private String traceId;
    private String triggerEventId;
    private String userId;
    private Long segmentId;
    private String status;
    private Integer currentStepNo;
    private String message;
    private LocalDateTime triggerTime;
    private LocalDateTime finishedTime;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedTime;
}
