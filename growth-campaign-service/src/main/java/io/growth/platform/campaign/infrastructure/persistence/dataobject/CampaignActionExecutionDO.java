package io.growth.platform.campaign.infrastructure.persistence.dataobject;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("gp_campaign_action_execution")
public class CampaignActionExecutionDO {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long executionId;
    private Long campaignId;
    private Integer stepNo;
    private String actionType;
    private String actionProvider;
    private String executionMode;
    private String dispatchId;
    private String status;
    private String message;
    private LocalDateTime executedTime;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdTime;
}
