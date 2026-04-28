package io.growth.platform.campaign.infrastructure.persistence.repository;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import io.growth.platform.campaign.api.enums.ActionExecutionStatus;
import io.growth.platform.campaign.domain.model.CampaignActionExecution;
import io.growth.platform.campaign.domain.repository.CampaignActionExecutionRepository;
import io.growth.platform.campaign.infrastructure.persistence.converter.CampaignActionExecutionConverter;
import io.growth.platform.campaign.infrastructure.persistence.dataobject.CampaignActionExecutionDO;
import io.growth.platform.campaign.infrastructure.persistence.mapper.CampaignActionExecutionMapper;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Repository
public class CampaignActionExecutionRepositoryImpl implements CampaignActionExecutionRepository {

    private final CampaignActionExecutionMapper mapper;
    private final CampaignActionExecutionConverter converter = CampaignActionExecutionConverter.INSTANCE;

    public CampaignActionExecutionRepositoryImpl(CampaignActionExecutionMapper mapper) {
        this.mapper = mapper;
    }

    @Override
    public void batchInsert(Long executionId, Long campaignId, List<CampaignActionExecution> actionExecutions) {
        if (actionExecutions == null || actionExecutions.isEmpty()) {
            return;
        }
        for (int i = 0; i < actionExecutions.size(); i++) {
            CampaignActionExecution actionExecution = actionExecutions.get(i);
            CampaignActionExecutionDO actionExecutionDO = converter.toDataObject(actionExecution);
            actionExecutionDO.setExecutionId(executionId);
            actionExecutionDO.setCampaignId(campaignId);
            actionExecutionDO.setStepNo(actionExecution.getStepNo() != null ? actionExecution.getStepNo() : i + 1);
            mapper.insert(actionExecutionDO);
            actionExecution.setId(actionExecutionDO.getId());
        }
    }

    @Override
    public void update(CampaignActionExecution actionExecution) {
        mapper.updateById(converter.toDataObject(actionExecution));
    }

    @Override
    public Optional<CampaignActionExecution> findById(Long id) {
        return Optional.ofNullable(mapper.selectById(id)).map(converter::toDomain);
    }

    @Override
    public Optional<CampaignActionExecution> findByDispatchId(String dispatchId) {
        LambdaQueryWrapper<CampaignActionExecutionDO> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(CampaignActionExecutionDO::getDispatchId, dispatchId);
        return Optional.ofNullable(mapper.selectOne(wrapper)).map(converter::toDomain);
    }

    @Override
    public List<CampaignActionExecution> findByStatuses(List<ActionExecutionStatus> statuses, int limit) {
        if (statuses == null || statuses.isEmpty()) {
            return List.of();
        }
        LambdaQueryWrapper<CampaignActionExecutionDO> wrapper = new LambdaQueryWrapper<>();
        wrapper.in(CampaignActionExecutionDO::getStatus, statuses.stream().map(Enum::name).toList())
                .orderByAsc(CampaignActionExecutionDO::getExecutedTime)
                .orderByAsc(CampaignActionExecutionDO::getId)
                .last("limit " + limit);
        return mapper.selectList(wrapper).stream().map(converter::toDomain).toList();
    }

    @Override
    public List<CampaignActionExecution> findByExecutionId(Long executionId) {
        LambdaQueryWrapper<CampaignActionExecutionDO> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(CampaignActionExecutionDO::getExecutionId, executionId)
                .orderByAsc(CampaignActionExecutionDO::getStepNo)
                .orderByAsc(CampaignActionExecutionDO::getId);
        List<CampaignActionExecutionDO> dataObjects = mapper.selectList(wrapper);
        List<CampaignActionExecution> actionExecutions = new ArrayList<>(dataObjects.size());
        for (CampaignActionExecutionDO dataObject : dataObjects) {
            actionExecutions.add(converter.toDomain(dataObject));
        }
        return actionExecutions;
    }
}
