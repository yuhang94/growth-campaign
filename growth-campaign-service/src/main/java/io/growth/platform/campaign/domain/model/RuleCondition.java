package io.growth.platform.campaign.domain.model;

import io.growth.platform.campaign.api.enums.AttributeSource;
import io.growth.platform.campaign.api.enums.ConditionOperator;
import io.growth.platform.campaign.api.enums.ConditionRelation;
import lombok.Data;

import java.util.List;

/**
 * 规则条件节点（复合模式）。
 *
 * <p>分组节点：{@code relation} + {@code children}
 * <p>叶子节点：{@code source} + {@code attributeKey} + {@code operator} + {@code value}/{@code values}
 */
@Data
public class RuleCondition {

    // ---- 分组节点字段 ----
    private ConditionRelation relation;
    private List<RuleCondition> children;

    // ---- 叶子节点字段 ----
    private AttributeSource source;
    private String attributeKey;
    private ConditionOperator operator;
    private String value;
    private List<String> values;

    public boolean isLeaf() {
        return attributeKey != null;
    }
}
