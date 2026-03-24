package io.growth.platform.campaign.infrastructure.persistence.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import io.growth.platform.campaign.infrastructure.persistence.dataobject.CampaignActionExecutionDO;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface CampaignActionExecutionMapper extends BaseMapper<CampaignActionExecutionDO> {
}
