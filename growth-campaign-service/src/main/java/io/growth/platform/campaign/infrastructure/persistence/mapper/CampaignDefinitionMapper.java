package io.growth.platform.campaign.infrastructure.persistence.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import io.growth.platform.campaign.infrastructure.persistence.dataobject.CampaignDefinitionDO;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface CampaignDefinitionMapper extends BaseMapper<CampaignDefinitionDO> {
}
