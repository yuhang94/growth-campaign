package io.growth.platform.campaign.infrastructure.persistence.dataobject;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("gp_campaign_trigger_rule")
public class CampaignTriggerRuleDO {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long campaignId;
    private String eventName;
    private Long segmentId;
    private String conditionsJson;
    private Boolean frequencyEnabled;
    private Integer dedupWindowSec;
    private Integer frequencyWindowSec;
    private Integer frequencyLimit;
    private String frequencyFailStrategy;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedTime;
}
