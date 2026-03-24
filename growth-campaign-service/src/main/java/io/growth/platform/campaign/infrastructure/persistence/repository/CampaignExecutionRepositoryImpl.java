package io.growth.platform.campaign.infrastructure.persistence.repository;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import io.growth.platform.campaign.domain.model.CampaignActionExecution;
import io.growth.platform.campaign.domain.model.CampaignExecution;
import io.growth.platform.campaign.domain.repository.CampaignExecutionRepository;
import io.growth.platform.campaign.infrastructure.persistence.converter.CampaignActionExecutionConverter;
import io.growth.platform.campaign.infrastructure.persistence.converter.CampaignExecutionConverter;
import io.growth.platform.campaign.infrastructure.persistence.dataobject.CampaignActionExecutionDO;
import io.growth.platform.campaign.infrastructure.persistence.dataobject.CampaignExecutionDO;
import io.growth.platform.campaign.infrastructure.persistence.mapper.CampaignActionExecutionMapper;
import io.growth.platform.campaign.infrastructure.persistence.mapper.CampaignExecutionMapper;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public class CampaignExecutionRepositoryImpl implements CampaignExecutionRepository {

    private final CampaignExecutionMapper executionMapper;
    private final CampaignActionExecutionMapper actionExecutionMapper;
    private final CampaignExecutionConverter executionConverter = CampaignExecutionConverter.INSTANCE;
    private final CampaignActionExecutionConverter actionExecutionConverter = CampaignActionExecutionConverter.INSTANCE;

    public CampaignExecutionRepositoryImpl(CampaignExecutionMapper executionMapper,
                                           CampaignActionExecutionMapper actionExecutionMapper) {
        this.executionMapper = executionMapper;
        this.actionExecutionMapper = actionExecutionMapper;
    }

    @Override
    public void insert(CampaignExecution execution) {
        CampaignExecutionDO executionDO = executionConverter.toDataObject(execution);
        executionMapper.insert(executionDO);
        execution.setId(executionDO.getId());
    }

    @Override
    public boolean reserve(CampaignExecution execution) {
        CampaignExecutionDO executionDO = executionConverter.toDataObject(execution);
        try {
            executionMapper.insert(executionDO);
            execution.setId(executionDO.getId());
            return true;
        } catch (DuplicateKeyException ex) {
            return false;
        }
    }

    @Override
    public void update(CampaignExecution execution) {
        CampaignExecutionDO executionDO = executionConverter.toDataObject(execution);
        executionMapper.updateById(executionDO);
    }

    @Override
    public Optional<CampaignExecution> findById(Long id) {
        CampaignExecutionDO executionDO = executionMapper.selectById(id);
        if (executionDO == null) {
            return Optional.empty();
        }
        return Optional.of(assembleExecution(executionDO));
    }

    @Override
    public Optional<CampaignExecution> findByDedupKey(Long campaignId, String triggerEventId, String userId) {
        LambdaQueryWrapper<CampaignExecutionDO> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(CampaignExecutionDO::getCampaignId, campaignId)
                .eq(CampaignExecutionDO::getTriggerEventId, triggerEventId)
                .eq(CampaignExecutionDO::getUserId, userId);
        CampaignExecutionDO executionDO = executionMapper.selectOne(wrapper);
        if (executionDO == null) {
            return Optional.empty();
        }
        return Optional.of(assembleExecution(executionDO));
    }

    private CampaignExecution assembleExecution(CampaignExecutionDO executionDO) {
        CampaignExecution execution = executionConverter.toDomain(executionDO);
        LambdaQueryWrapper<CampaignActionExecutionDO> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(CampaignActionExecutionDO::getExecutionId, executionDO.getId())
                .orderByAsc(CampaignActionExecutionDO::getStepNo)
                .orderByAsc(CampaignActionExecutionDO::getId);
        List<CampaignActionExecution> actionExecutions = actionExecutionMapper.selectList(wrapper).stream()
                .map(actionExecutionConverter::toDomain)
                .toList();
        execution.setActionExecutions(actionExecutions);
        return execution;
    }
}
