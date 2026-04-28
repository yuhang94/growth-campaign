package io.growth.platform.campaign.service;

import io.growth.platform.campaign.api.dto.NormalizedBehaviorEvent;
import io.growth.platform.campaign.api.enums.AttributeSource;
import io.growth.platform.campaign.api.enums.ConditionRelation;
import io.growth.platform.campaign.domain.model.CampaignTriggerRule;
import io.growth.platform.campaign.domain.model.RuleCondition;
import io.growth.platform.campaign.service.resolver.AttributeResolver;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class TriggerConditionEvaluator {

    private static final Logger log = LoggerFactory.getLogger(TriggerConditionEvaluator.class);

    private final List<AttributeResolver> resolvers;

    public TriggerConditionEvaluator(List<AttributeResolver> resolvers) {
        this.resolvers = resolvers;
    }

    /**
     * 对活动触发规则进行条件求值。
     *
     * @return null 表示所有条件通过；非 null 表示未通过（含失败原因描述）
     */
    public String findFirstFailedCondition(CampaignTriggerRule rule, NormalizedBehaviorEvent event) {
        RuleCondition root = rule.getRootCondition();
        if (root == null) {
            return null;
        }

        // Pass 1: 遍历树收集所有叶子节点的 attributeKey，按 source 分组
        Map<AttributeSource, List<String>> keysBySource = new HashMap<>();
        collectKeys(root, keysBySource);

        // Pass 2: 按 source 批量 resolve，保留现有 AttributeResolver 策略
        Map<AttributeSource, Map<String, String>> resolvedBySource = new HashMap<>();
        for (Map.Entry<AttributeSource, List<String>> entry : keysBySource.entrySet()) {
            resolvedBySource.put(entry.getKey(), resolveAttributes(entry.getKey(), entry.getValue(), event));
        }

        // Pass 3: 递归求值树
        boolean matched = evaluateNode(root, resolvedBySource);
        return matched ? null : "condition_not_matched";
    }

    // ---- Pass 1 ----

    private void collectKeys(RuleCondition node, Map<AttributeSource, List<String>> keysBySource) {
        if (node.isLeaf()) {
            keysBySource.computeIfAbsent(node.getSource(), k -> new ArrayList<>())
                    .add(node.getAttributeKey());
        } else {
            if (node.getChildren() != null) {
                for (RuleCondition child : node.getChildren()) {
                    collectKeys(child, keysBySource);
                }
            }
        }
    }

    // ---- Pass 2 ----

    private Map<String, String> resolveAttributes(AttributeSource source, List<String> keys, NormalizedBehaviorEvent event) {
        return resolvers.stream()
                .filter(r -> r.source() == source)
                .findFirst()
                .map(r -> r.resolve(event.getUserId(), keys, event))
                .orElseGet(() -> {
                    log.warn("No AttributeResolver found for source={}", source);
                    return Map.of();
                });
    }

    // ---- Pass 3 ----

    private boolean evaluateNode(RuleCondition node, Map<AttributeSource, Map<String, String>> resolvedBySource) {
        if (node.isLeaf()) {
            String actual = resolvedBySource
                    .getOrDefault(node.getSource(), Map.of())
                    .get(node.getAttributeKey());
            return matches(node, actual);
        }

        List<RuleCondition> children = node.getChildren();
        if (children == null || children.isEmpty()) {
            return true;
        }

        ConditionRelation relation = node.getRelation() != null ? node.getRelation() : ConditionRelation.AND;
        if (relation == ConditionRelation.AND) {
            for (RuleCondition child : children) {
                if (!evaluateNode(child, resolvedBySource)) return false;
            }
            return true;
        } else {
            for (RuleCondition child : children) {
                if (evaluateNode(child, resolvedBySource)) return true;
            }
            return false;
        }
    }

    // ---- 比较逻辑（不变） ----

    private boolean matches(RuleCondition condition, String actual) {
        return switch (condition.getOperator()) {
            case EQ -> actual != null && actual.equals(condition.getValue());
            case NEQ -> !String.valueOf(condition.getValue()).equals(actual);
            case CONTAINS -> actual != null && actual.contains(condition.getValue());
            case IN -> condition.getValues() != null && condition.getValues().contains(actual);
            case NOT_IN -> condition.getValues() == null || !condition.getValues().contains(actual);
            case GT, GTE, LT, LTE -> compareNumeric(condition, actual);
        };
    }

    private boolean compareNumeric(RuleCondition condition, String actual) {
        if (actual == null || condition.getValue() == null) {
            return false;
        }
        try {
            double actualNum = Double.parseDouble(actual);
            double expected = Double.parseDouble(condition.getValue());
            return switch (condition.getOperator()) {
                case GT -> actualNum > expected;
                case GTE -> actualNum >= expected;
                case LT -> actualNum < expected;
                case LTE -> actualNum <= expected;
                default -> false;
            };
        } catch (NumberFormatException e) {
            log.warn("Non-numeric value for operator {}: attributeKey={}, actual={}, expected={}",
                    condition.getOperator(), condition.getAttributeKey(), actual, condition.getValue());
            return false;
        }
    }
}
