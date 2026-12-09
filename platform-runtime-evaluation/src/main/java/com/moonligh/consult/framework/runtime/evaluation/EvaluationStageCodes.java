package com.moonligh.consult.framework.runtime.evaluation;

/** 领域无关的字符串评测阶段。禁止 offset + 文书整数码。 */
public final class EvaluationStageCodes {

    public static final String ANALYSIS_SYNC = "ANALYSIS_SYNC";
    public static final String ANALYSIS_ORGANIZE = "ANALYSIS_ORGANIZE";
    public static final String ANALYSIS_DISPUTE = "ANALYSIS_DISPUTE";
    public static final String ANALYSIS_P03 = "ANALYSIS_P03";
    public static final String ANALYSIS_P05 = "ANALYSIS_P05";
    public static final String ANALYSIS_RESULT_PACKAGE = "ANALYSIS_RESULT_PACKAGE";
    public static final String ANALYSIS_MATERIAL_CONFIRM = "ANALYSIS_MATERIAL_CONFIRM";
    public static final String ANALYSIS_RESULT_JUDGMENT = "ANALYSIS_RESULT_JUDGMENT";
    public static final String ANALYSIS_RESULT_LAW = "ANALYSIS_RESULT_LAW";
    public static final String ANALYSIS_RESULT_OPINION = "ANALYSIS_RESULT_OPINION";
    public static final String ANALYSIS_RESULT_EVIDENCE = "ANALYSIS_RESULT_EVIDENCE";
    public static final String ANALYSIS_RESULT_EXTEND = "ANALYSIS_RESULT_EXTEND";

    public static final String DRAFT_INPUT = "DRAFT_INPUT";
    public static final String DRAFT_PLAN = "DRAFT_PLAN";
    public static final String DRAFT_BODY = "DRAFT_BODY";
    public static final String DRAFT_VALIDATE = "DRAFT_VALIDATE";
    public static final String DRAFT_PUBLISH = "DRAFT_PUBLISH";

    private EvaluationStageCodes() {}
}
