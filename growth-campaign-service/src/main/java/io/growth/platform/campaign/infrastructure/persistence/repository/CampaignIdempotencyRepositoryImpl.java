package io.growth.platform.campaign.infrastructure.persistence.repository;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import io.growth.platform.campaign.domain.repository.CampaignIdempotencyRepository;
import io.growth.platform.campaign.infrastructure.persistence.dataobject.CampaignExecutionDO;
import io.growth.platform.campaign.infrastructure.persistence.mapper.CampaignExecutionMapper;
import org.springframework.stereotype.Repository;

@Repository
public class CampaignIdempotencyRepositoryImpl implements CampaignIdempotencyRepository {

    private final CampaignExecutionMapper executionMapper;

    public CampaignIdempotencyRepositoryImpl(CampaignExecutionMapper executionMapper) {
        this.executionMapper = executionMapper;
    }

    @Override
    public boolean acquireExecution(Long campaignId, String triggerEventId, String userId) {
        LambdaQueryWrapper<CampaignExecutionDO> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(CampaignExecutionDO::getCampaignId, campaignId)
                .eq(CampaignExecutionDO::getTriggerEventId, triggerEventId)
                .eq(CampaignExecutionDO::getUserId, userId);
        return executionMapper.selectCount(wrapper) == 0;
    }
}
