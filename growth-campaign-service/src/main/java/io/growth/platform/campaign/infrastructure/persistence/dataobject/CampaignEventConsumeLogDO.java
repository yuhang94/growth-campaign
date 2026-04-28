package io.growth.platform.campaign.infrastructure.persistence.dataobject;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("gp_campaign_event_consume_log")
public class CampaignEventConsumeLogDO {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String sourceTopic;
    private String eventId;
    private String eventName;
    private String userId;
    private String traceId;
    private String consumeStatus;
    private LocalDateTime expiredTime;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedTime;
}
