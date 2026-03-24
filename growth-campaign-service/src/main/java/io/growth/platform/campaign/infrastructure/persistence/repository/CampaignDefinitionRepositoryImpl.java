package io.growth.platform.campaign.infrastructure.persistence.repository;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import io.growth.platform.campaign.api.enums.CampaignStatus;
import io.growth.platform.campaign.domain.model.CampaignAction;
import io.growth.platform.campaign.domain.model.CampaignDefinition;
import io.growth.platform.campaign.domain.model.CampaignTriggerRule;
import io.growth.platform.campaign.domain.repository.CampaignDefinitionRepository;
import io.growth.platform.campaign.infrastructure.persistence.converter.CampaignActionConverter;
import io.growth.platform.campaign.infrastructure.persistence.converter.CampaignDefinitionConverter;
import io.growth.platform.campaign.infrastructure.persistence.converter.CampaignTriggerRuleConverter;
import io.growth.platform.campaign.infrastructure.persistence.dataobject.CampaignActionDO;
import io.growth.platform.campaign.infrastructure.persistence.dataobject.CampaignDefinitionDO;
import io.growth.platform.campaign.infrastructure.persistence.dataobject.CampaignTriggerRuleDO;
import io.growth.platform.campaign.infrastructure.persistence.mapper.CampaignActionMapper;
import io.growth.platform.campaign.infrastructure.persistence.mapper.CampaignDefinitionMapper;
import io.growth.platform.campaign.infrastructure.persistence.mapper.CampaignTriggerRuleMapper;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

@Repository
public class CampaignDefinitionRepositoryImpl implements CampaignDefinitionRepository {

    private final CampaignDefinitionMapper definitionMapper;
    private final CampaignTriggerRuleMapper triggerRuleMapper;
    private final CampaignActionMapper actionMapper;
    private final CampaignDefinitionConverter definitionConverter = CampaignDefinitionConverter.INSTANCE;
    private final CampaignTriggerRuleConverter triggerRuleConverter = CampaignTriggerRuleConverter.INSTANCE;
    private final CampaignActionConverter actionConverter = CampaignActionConverter.INSTANCE;

    public CampaignDefinitionRepositoryImpl(CampaignDefinitionMapper definitionMapper,
                                            CampaignTriggerRuleMapper triggerRuleMapper,
                                            CampaignActionMapper actionMapper) {
        this.definitionMapper = definitionMapper;
        this.triggerRuleMapper = triggerRuleMapper;
        this.actionMapper = actionMapper;
    }

    @Override
    @Transactional
    public void insert(CampaignDefinition campaign) {
        CampaignDefinitionDO definitionDO = definitionConverter.toDataObject(campaign);
        definitionMapper.insert(definitionDO);
        campaign.setId(definitionDO.getId());

        insertTriggerRule(campaign.getId(), campaign.getTriggerRule());
        insertActions(campaign.getId(), campaign.getActions());
    }

    @Override
    @Transactional
    public void update(CampaignDefinition campaign) {
        CampaignDefinitionDO definitionDO = definitionConverter.toDataObject(campaign);
        definitionMapper.updateById(definitionDO);

        LambdaQueryWrapper<CampaignTriggerRuleDO> deleteTriggerRule = new LambdaQueryWrapper<>();
        deleteTriggerRule.eq(CampaignTriggerRuleDO::getCampaignId, campaign.getId());
        triggerRuleMapper.delete(deleteTriggerRule);

        LambdaQueryWrapper<CampaignActionDO> deleteActions = new LambdaQueryWrapper<>();
        deleteActions.eq(CampaignActionDO::getCampaignId, campaign.getId());
        actionMapper.delete(deleteActions);

        insertTriggerRule(campaign.getId(), campaign.getTriggerRule());
        insertActions(campaign.getId(), campaign.getActions());
    }

    @Override
    public Optional<CampaignDefinition> findById(Long id) {
        CampaignDefinitionDO definitionDO = definitionMapper.selectById(id);
        return Optional.ofNullable(definitionDO).map(this::assembleCampaign);
    }

    @Override
    public Optional<CampaignDefinition> findByCode(String campaignCode) {
        LambdaQueryWrapper<CampaignDefinitionDO> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(CampaignDefinitionDO::getCampaignCode, campaignCode);
        CampaignDefinitionDO definitionDO = definitionMapper.selectOne(wrapper);
        return Optional.ofNullable(definitionDO).map(this::assembleCampaign);
    }

    @Override
    public List<CampaignDefinition> findOnlineByEventName(String eventName) {
        LambdaQueryWrapper<CampaignTriggerRuleDO> triggerRuleWrapper = new LambdaQueryWrapper<>();
        triggerRuleWrapper.eq(CampaignTriggerRuleDO::getEventName, eventName);
        List<CampaignTriggerRuleDO> triggerRuleDOS = triggerRuleMapper.selectList(triggerRuleWrapper);
        if (triggerRuleDOS.isEmpty()) {
            return Collections.emptyList();
        }

        List<Long> campaignIds = triggerRuleDOS.stream()
                .map(CampaignTriggerRuleDO::getCampaignId)
                .distinct()
                .toList();
        LambdaQueryWrapper<CampaignDefinitionDO> definitionWrapper = new LambdaQueryWrapper<>();
        definitionWrapper.in(CampaignDefinitionDO::getId, campaignIds)
                .eq(CampaignDefinitionDO::getStatus, CampaignStatus.ONLINE.name())
                .orderByDesc(CampaignDefinitionDO::getPriority)
                .orderByAsc(CampaignDefinitionDO::getId);
        List<CampaignDefinitionDO> definitionDOS = definitionMapper.selectList(definitionWrapper);
        return definitionDOS.stream().map(this::assembleCampaign).toList();
    }

    @Override
    public List<CampaignDefinition> findAll() {
        LambdaQueryWrapper<CampaignDefinitionDO> wrapper = new LambdaQueryWrapper<>();
        wrapper.orderByDesc(CampaignDefinitionDO::getId);
        return definitionMapper.selectList(wrapper).stream().map(this::assembleCampaign).toList();
    }

    private CampaignDefinition assembleCampaign(CampaignDefinitionDO definitionDO) {
        CampaignDefinition campaign = definitionConverter.toDomain(definitionDO);

        LambdaQueryWrapper<CampaignTriggerRuleDO> triggerRuleWrapper = new LambdaQueryWrapper<>();
        triggerRuleWrapper.eq(CampaignTriggerRuleDO::getCampaignId, definitionDO.getId());
        CampaignTriggerRuleDO triggerRuleDO = triggerRuleMapper.selectOne(triggerRuleWrapper);
        if (triggerRuleDO != null) {
            campaign.setTriggerRule(triggerRuleConverter.toDomain(triggerRuleDO));
        }

        LambdaQueryWrapper<CampaignActionDO> actionWrapper = new LambdaQueryWrapper<>();
        actionWrapper.eq(CampaignActionDO::getCampaignId, definitionDO.getId())
                .orderByAsc(CampaignActionDO::getStepNo)
                .orderByAsc(CampaignActionDO::getId);
        List<CampaignActionDO> actionDOS = actionMapper.selectList(actionWrapper);
        List<CampaignAction> actions = new ArrayList<>();
        for (CampaignActionDO actionDO : actionDOS) {
            actions.add(actionConverter.toDomain(actionDO));
        }
        campaign.setActions(actions);

        return campaign;
    }

    private void insertTriggerRule(Long campaignId, CampaignTriggerRule triggerRule) {
        if (triggerRule == null) {
            return;
        }
        CampaignTriggerRuleDO triggerRuleDO = triggerRuleConverter.toDataObject(triggerRule);
        triggerRuleDO.setCampaignId(campaignId);
        triggerRuleMapper.insert(triggerRuleDO);
    }

    private void insertActions(Long campaignId, List<CampaignAction> actions) {
        if (actions == null || actions.isEmpty()) {
            return;
        }
        for (CampaignAction action : actions) {
            CampaignActionDO actionDO = actionConverter.toDataObject(action);
            actionDO.setCampaignId(campaignId);
            actionMapper.insert(actionDO);
        }
    }
}
