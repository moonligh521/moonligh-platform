package com.moonligh.consult.framework.runtime.evaluation;

/**
 * 人工审核决策类型。禁止一个“审核通过”字段兼任全部含义。
 */
public enum ReviewDecisionType {
    QUALITY_SAMPLE,
    RELEASE_APPROVAL,
    EXTERNAL_SIGNOFF,
    BUSINESS_CONFIRMATION
}
