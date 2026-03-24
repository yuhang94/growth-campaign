package io.growth.platform.campaign.infrastructure.persistence.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import io.growth.platform.campaign.infrastructure.persistence.dataobject.CampaignActionDO;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface CampaignActionMapper extends BaseMapper<CampaignActionDO> {
}
