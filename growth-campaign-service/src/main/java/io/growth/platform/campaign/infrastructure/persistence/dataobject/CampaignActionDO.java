package io.growth.platform.campaign.infrastructure.persistence.dataobject;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("gp_campaign_action")
public class CampaignActionDO {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long campaignId;
    private Integer stepNo;
    private String actionType;
    private String actionProvider;
    private String executionMode;
    private Integer timeoutSec;
    private Integer maxRetryCount;
    private String actionConfigJson;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedTime;
}
