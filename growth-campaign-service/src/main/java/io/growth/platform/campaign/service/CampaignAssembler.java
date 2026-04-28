package io.growth.platform.campaign.service;

import io.growth.platform.campaign.api.dto.CampaignActionDTO;
import io.growth.platform.campaign.api.dto.CampaignActionExecutionDTO;
import io.growth.platform.campaign.api.dto.CampaignCreateRequest;
import io.growth.platform.campaign.api.dto.CampaignDTO;
import io.growth.platform.campaign.api.dto.CampaignExecutionDTO;
import io.growth.platform.campaign.api.dto.CampaignTriggerRuleDTO;
import io.growth.platform.campaign.api.dto.RuleConditionDTO;
import io.growth.platform.campaign.api.enums.ActionExecutionMode;
import io.growth.platform.campaign.api.enums.FrequencyFailStrategy;
import io.growth.platform.campaign.domain.model.CampaignAction;
import io.growth.platform.campaign.domain.model.CampaignActionExecution;
import io.growth.platform.campaign.domain.model.CampaignDefinition;
import io.growth.platform.campaign.domain.model.CampaignExecution;
import io.growth.platform.campaign.domain.model.CampaignTriggerRule;
import io.growth.platform.campaign.domain.model.RuleCondition;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Component
public class CampaignAssembler {

    public CampaignDefinition toCampaignDefinition(CampaignCreateRequest request) {
        CampaignDefinition campaign = new CampaignDefinition();
        campaign.setCampaignCode(request.getCampaignCode());
        campaign.setCampaignName(request.getCampaignName());
        campaign.setDescription(request.getDescription());
        campaign.setTriggerType(request.getTriggerType());
        campaign.setPriority(request.getPriority() != null ? request.getPriority() : 0);
        campaign.setDefaultExecutionMode(request.getDefaultExecutionMode() != null
                ? request.getDefaultExecutionMode()
                : ActionExecutionMode.SYNC);
        campaign.setStartTime(request.getStartTime());
        campaign.setEndTime(request.getEndTime());
        campaign.setTriggerRule(toTriggerRule(request.getTriggerRule()));
        campaign.setActions(toActions(request.getActions(), campaign.getDefaultExecutionMode()));
        campaign.setCreatedTime(LocalDateTime.now());
        campaign.setUpdatedTime(campaign.getCreatedTime());
        return campaign;
    }

    public CampaignTriggerRule toTriggerRule(CampaignTriggerRuleDTO dto) {
        CampaignTriggerRule rule = new CampaignTriggerRule();
        rule.setEventName(dto.getEventName());
        rule.setSegmentId(dto.getSegmentId());
        rule.setFrequencyEnabled(dto.getFrequencyEnabled() != null ? dto.getFrequencyEnabled() : Boolean.TRUE);
        rule.setDedupWindowSec(dto.getDedupWindowSec() != null ? dto.getDedupWindowSec() : 0);
        rule.setFrequencyWindowSec(dto.getFrequencyWindowSec() != null ? dto.getFrequencyWindowSec() : rule.getDedupWindowSec());
        rule.setFrequencyLimit(dto.getFrequencyLimit() != null ? dto.getFrequencyLimit() : 1);
        rule.setFrequencyFailStrategy(dto.getFrequencyFailStrategy() != null
                ? dto.getFrequencyFailStrategy()
                : FrequencyFailStrategy.OPEN);
        rule.setRootCondition(toRuleCondition(dto.getRootCondition()));
        return rule;
    }

    private RuleCondition toRuleCondition(RuleConditionDTO dto) {
        if (dto == null) {
            return null;
        }
        RuleCondition condition = new RuleCondition();
        condition.setRelation(dto.getRelation());
        condition.setSource(dto.getSource());
        condition.setAttributeKey(dto.getAttributeKey());
        condition.setOperator(dto.getOperator());
        condition.setValue(dto.getValue());
        condition.setValues(dto.getValues());
        if (dto.getChildren() != null) {
            condition.setChildren(dto.getChildren().stream()
                    .map(this::toRuleCondition)
                    .collect(Collectors.toList()));
        }
        return condition;
    }

    public List<CampaignAction> toActions(List<CampaignActionDTO> dtos, ActionExecutionMode defaultExecutionMode) {
        List<CampaignAction> actions = new ArrayList<>();
        for (CampaignActionDTO dto : dtos) {
            CampaignAction action = new CampaignAction();
            action.setStepNo(dto.getStepNo());
            action.setActionType(dto.getActionType());
            action.setActionProvider(dto.getActionProvider());
            action.setExecutionMode(dto.getExecutionMode() != null ? dto.getExecutionMode() : defaultExecutionMode);
            action.setTimeoutSec(dto.getTimeoutSec() != null ? dto.getTimeoutSec() : 300);
            action.setMaxRetryCount(dto.getMaxRetryCount() != null ? dto.getMaxRetryCount() : 3);
            action.setActionConfig(dto.getActionConfig());
            actions.add(action);
        }
        return actions;
    }

    public CampaignDTO toDTO(CampaignDefinition campaign) {
        CampaignDTO dto = new CampaignDTO();
        dto.setId(campaign.getId());
        dto.setCampaignCode(campaign.getCampaignCode());
        dto.setCampaignName(campaign.getCampaignName());
        dto.setDescription(campaign.getDescription());
        dto.setTriggerType(campaign.getTriggerType());
        dto.setPriority(campaign.getPriority());
        dto.setDefaultExecutionMode(campaign.getDefaultExecutionMode());
        dto.setStatus(campaign.getStatus());
        dto.setStartTime(campaign.getStartTime());
        dto.setEndTime(campaign.getEndTime());
        dto.setCreatedTime(campaign.getCreatedTime());
        dto.setUpdatedTime(campaign.getUpdatedTime());

        CampaignTriggerRuleDTO triggerRule = new CampaignTriggerRuleDTO();
        triggerRule.setEventName(campaign.getTriggerRule().getEventName());
        triggerRule.setSegmentId(campaign.getTriggerRule().getSegmentId());
        triggerRule.setFrequencyEnabled(campaign.getTriggerRule().getFrequencyEnabled());
        triggerRule.setDedupWindowSec(campaign.getTriggerRule().getDedupWindowSec());
        triggerRule.setFrequencyWindowSec(campaign.getTriggerRule().getFrequencyWindowSec());
        triggerRule.setFrequencyLimit(campaign.getTriggerRule().getFrequencyLimit());
        triggerRule.setFrequencyFailStrategy(campaign.getTriggerRule().getFrequencyFailStrategy());
        triggerRule.setRootCondition(toRuleConditionDTO(campaign.getTriggerRule().getRootCondition()));
        dto.setTriggerRule(triggerRule);

        List<CampaignActionDTO> actions = new ArrayList<>();
        for (CampaignAction action : campaign.getActions()) {
            CampaignActionDTO actionDTO = new CampaignActionDTO();
            actionDTO.setStepNo(action.getStepNo());
            actionDTO.setActionType(action.getActionType());
            actionDTO.setActionProvider(action.getActionProvider());
            actionDTO.setExecutionMode(action.getExecutionMode());
            actionDTO.setTimeoutSec(action.getTimeoutSec());
            actionDTO.setMaxRetryCount(action.getMaxRetryCount());
            actionDTO.setActionConfig(action.getActionConfig());
            actions.add(actionDTO);
        }
        dto.setActions(actions);
        return dto;
    }

    private RuleConditionDTO toRuleConditionDTO(RuleCondition condition) {
        if (condition == null) {
            return null;
        }
        RuleConditionDTO dto = new RuleConditionDTO();
        dto.setRelation(condition.getRelation());
        dto.setSource(condition.getSource());
        dto.setAttributeKey(condition.getAttributeKey());
        dto.setOperator(condition.getOperator());
        dto.setValue(condition.getValue());
        dto.setValues(condition.getValues());
        if (condition.getChildren() != null) {
            dto.setChildren(condition.getChildren().stream()
                    .map(this::toRuleConditionDTO)
                    .collect(Collectors.toList()));
        }
        return dto;
    }

    public CampaignExecutionDTO toExecutionDTO(CampaignExecution execution) {
        CampaignExecutionDTO dto = new CampaignExecutionDTO();
        dto.setId(execution.getId());
        dto.setCampaignId(execution.getCampaignId());
        dto.setTraceId(execution.getTraceId());
        dto.setTriggerEventId(execution.getTriggerEventId());
        dto.setUserId(execution.getUserId());
        dto.setSegmentId(execution.getSegmentId());
        dto.setStatus(execution.getStatus());
        dto.setCurrentStepNo(execution.getCurrentStepNo());
        dto.setMessage(execution.getMessage());
        dto.setTriggerTime(execution.getTriggerTime());
        dto.setFinishedTime(execution.getFinishedTime());

        List<CampaignActionExecutionDTO> actionExecutions = new ArrayList<>();
        for (CampaignActionExecution actionExecution : execution.getActionExecutions()) {
            CampaignActionExecutionDTO actionExecutionDTO = new CampaignActionExecutionDTO();
            actionExecutionDTO.setId(actionExecution.getId());
            actionExecutionDTO.setActionType(actionExecution.getActionType());
            actionExecutionDTO.setActionProvider(actionExecution.getActionProvider());
            actionExecutionDTO.setExecutionMode(actionExecution.getExecutionMode());
            actionExecutionDTO.setDispatchId(actionExecution.getDispatchId());
            actionExecutionDTO.setStatus(actionExecution.getStatus());
            actionExecutionDTO.setMessage(actionExecution.getMessage());
            actionExecutionDTO.setExecutedTime(actionExecution.getExecutedTime());
            actionExecutions.add(actionExecutionDTO);
        }
        dto.setActionExecutions(actionExecutions);
        return dto;
    }
}
