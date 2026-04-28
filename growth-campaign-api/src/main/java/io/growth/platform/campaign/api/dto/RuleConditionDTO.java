package io.growth.platform.campaign.api.dto;

import io.growth.platform.campaign.api.enums.AttributeSource;
import io.growth.platform.campaign.api.enums.ConditionOperator;
import io.growth.platform.campaign.api.enums.ConditionRelation;
import lombok.Data;

import java.util.List;

/**
 * 规则条件节点，支持任意嵌套（复合模式）。
 *
 * <p>分组节点：{@code relation} + {@code children}，{@code attributeKey} 为 null。
 * <p>叶子节点：{@code source} + {@code attributeKey} + {@code operator} + {@code value}/{@code values}，
 * {@code children} 为 null。
 */
@Data
public class RuleConditionDTO {

    // ---- 分组节点字段 ----

    /** AND / OR，仅分组节点使用 */
    private ConditionRelation relation;

    /** 子节点列表，仅分组节点使用 */
    private List<RuleConditionDTO> children;

    // ---- 叶子节点字段 ----

    /** 属性来源：EVENT / USER_PROFILE / USER_BEHAVIOR */
    private AttributeSource source;

    /** 属性键名 */
    private String attributeKey;

    /** 比较算子 */
    private ConditionOperator operator;

    /** 单值比较（EQ / NEQ / GT / GTE / LT / LTE / CONTAINS） */
    private String value;

    /** 多值比较（IN / NOT_IN） */
    private List<String> values;

    public boolean isLeaf() {
        return attributeKey != null;
    }
}
