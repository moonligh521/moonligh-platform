package com.moonligh.consult.framework;

/**
 * 业务错误码，失败时放在 Result 的 code 里。
 * 1xxx 通用，11xx～13xx 挂号，21xx～30xx 营养，31xx 临床数据仓库，41xx 报告解读，51xx 合同审查。接口和数据库都传数字。
 */
public enum ErrorCode {

    UNKNOWN_ERROR(1000, "未知错误"),
    PARAM_INVALID(1001, "参数校验失败"),
    PARAM_MISSING(1002, "缺少必填参数"),
    TOO_MANY_REQUESTS(1003, "请求太频繁，请稍后再试。"),
    SERVICE_BUSY(1004, "服务繁忙，请稍后再试。"),

    CONSULTATION_NOT_FOUND(1101, "找不到这轮咨询。"),
    CARD_NOT_READY(1102, "咨询卡片尚未生成。"),
    URGENT_STOP(1103, "请先寻求紧急医疗帮助。"),
    CARD_PENDING_CONFIRMATION(1104, "请在卡片上修改或选择咨询档位。"),
    ALREADY_CONFIRMED(1105, "这轮咨询已经确认。"),
    INVALID_GENDER(1106, "性别须为 1 或 2。"),
    INVALID_AGE(1107, "年龄须为 1 到 120 的整数。"),
    INVALID_DURATION(1108, "病程须包含时长。"),
    EMPTY_CARD_PATCH(1109, "请至少修改一项。"),
    HUMAN_STOP(1110, "请转人工协助。"),
    SAFE_FALLBACK_STOP(1111, "系统暂时无法完成安全分流，请转人工协助。"),
    UNSUITABLE_STOP(1112, "当前线上渠道不适用，请选择线下就诊或转人工。"),
    PAYMENT_PENDING(1114, "支付尚未完成。"),
    ORDER_NOT_ALLOWED(1115, "请先确认咨询卡片。"),
    INVALID_PACKAGE(1116, "咨询档位须为 1、2、3 或 4。"),
    ALREADY_ORDERED(1117, "这轮咨询已经下过单。"),
    INQUIRY_CLOSED(1118, "当前问诊通道正在维护，请稍后再试。"),
    INVALID_DEPARTMENT(1119, "该科室当前未开通。"),
    PATIENT_NOT_FOUND(1120, "找不到这位就诊人。"),
    INVALID_PATIENT(1121, "请填写就诊人姓名、性别和年龄。"),
    INVALID_CONSULT_MINUTES(1122, "问诊时长须为 5、10、15、20 或 30 分钟。"),
    CONSULT_ENDED(1123, "本次问诊已结束。"),
    CONSULT_NOT_OWNED(1124, "找不到这轮咨询。"),
    CANNOT_DISABLE_FALLBACK(1125, "兜底全科不能停用。"),
    SPECIALTY_NO_COVERAGE(1126, "该科室医生或当日号源不足，暂不能开通。"),
    CONSULT_IN_PROGRESS(1127, "上一步还在处理，请稍候再试。"),
    CONSULT_PATIENT_BUSY(1128, "该就诊人已有进行中的问诊。"),
    PAY_CHANNEL_NOT_READY(1129, "该支付渠道尚未开通。"),
    BENEFIT_UNAVAILABLE(1130, "权益暂时不可用，请稍后再试。"),

    LOGIN_REQUIRED(1201, "请先登录。"),
    INVALID_MOBILE(1202, "请输入正确的手机号。"),
    INVALID_CAPTCHA(1203, "验证码不正确或已过期。"),
    SMS_TOO_FREQUENT(1204, "验证码发送过于频繁，请稍后再试。"),
    ACCOUNT_DISABLED(1205, "账号已停用。"),
    PERSON_ALREADY_BOUND(1206, "该就诊人已在当前账号下。"),
    STAFF_LOGIN_FAILED(1207, "用户名或密码不正确。"),

    DOCTOR_NOT_FOUND(1301, "找不到这位医生。"),
    INVALID_DOCTOR(1302, "请填写医生姓名、职称和科室。"),
    SCHEDULE_NOT_FOUND(1303, "找不到这条排班。"),
    SCHEDULE_CONFLICT(1304, "该医生此时段已有排班。"),
    DOCTOR_UNAVAILABLE(1305, "当前暂无合适医生，请稍后再试。"),

    /** 营养服务 21xx～30xx，各业务仓共用同一套错误码枚举。 */
    PATIENT_NOT_BOUND(2101, "未绑定就诊人"),
    PATIENT_VERSION_CONFLICT(2102, "患者版本已变化"),
    PROFILE_VERSION_CONFLICT(2103, "画像版本冲突"),
    SAFETY_NOT_ALLOWED(2201, "当次安全许可不允许自动配餐"),
    MEDICATION_RULE_NOT_COVERED(2202, "药物场景无已发布规则"),
    TARGET_RULE_MISSING(2301, "无已发布目标规则"),
    PROFESSIONAL_TARGET_REQUIRED(2302, "需要专业目标"),
    FOOD_DATA_REJECTED(2401, "关键营养数据未达门槛"),
    RECIPE_NOT_PUBLISHED(2402, "菜谱未发布或已失效"),
    PANTRY_VERSION_CONFLICT(2501, "库存版本冲突"),
    PANTRY_RESERVATION_FAILED(2502, "预留失败"),
    RECOMMENDATION_IN_PROGRESS(2601, "同范围任务单飞中"),
    RECOMMENDATION_EXPIRED(2602, "提交前版本复核失败"),
    SOLVER_INFEASIBLE(2603, "硬约束无解"),
    IDEMPOTENCY_CONFLICT(2604, "同键不同请求体"),
    PLAN_NOT_CONFIRMABLE(2701, "方案状态不可确认"),
    COOKING_DEVIATION_UNSUPPORTED(2801, "当前版本不接受执行偏差"),
    KILL_SWITCH_ACTIVE(3001, "能力已紧急停止"),

    /** 临床数据仓库 31xx。 */
    CHART_FACT_REJECTED(3101, "临床事实未接受"),
    CHART_UNAVAILABLE(3102, "病情档案暂不可用"),

    /** 报告解读 41xx。 */
    REPORT_TYPE_UNSUPPORTED(4101, "不支持的报告类型"),
    REPORT_PARSE_FAILED(4102, "解析失败或置信过低"),
    REPORT_PATIENT_INVALID(4103, "就诊人校验失败"),
    REPORT_KB_UNAVAILABLE(4104, "知识库不可用且不允许无依据解读"),
    REPORT_CRITICAL_HIT(4105, "危急值命中"),
    REPORT_RULE_PENDING_REVIEW(4106, "规则适用条件不足，待复核"),
    REPORT_INTERPRETATION_INVALID(4107, "解读校验未通过"),
    REPORT_IDENTITY_CONFLICT(4108, "报告身份与就诊人冲突"),
    REPORT_CRITICAL_COVERAGE_UNKNOWN(4109, "危急覆盖未知，不能判定安全"),
    REPORT_IDENTITY_MISSING(4110, "身份缺失，禁止自动归档"),

    /** 合同审查 51xx。 */
    CONTRACT_MATTER_NOT_FOUND(5101, "事项不存在或无权访问"),
    CONTRACT_DOCUMENT_NOT_FOUND(5102, "文档不存在或不属于可访问事项"),
    CONTRACT_REVIEW_NOT_FOUND(5103, "审查不存在或无权访问"),
    CONTRACT_PLAYBOOK_NOT_FOUND(5104, "检查配置或版本不存在"),
    CONTRACT_LEGAL_BASIS_SNAPSHOT_NOT_FOUND(5105, "法条快照不存在"),
    CONTRACT_EXPORT_NOT_FOUND(5106, "导出不存在"),
    CONTRACT_IDEMPOTENCY_CONFLICT(5110, "同一幂等键对应不同请求摘要"),
    CONTRACT_REVIEW_STATE_CONFLICT(5111, "当前审查阶段不允许执行该操作"),
    CONTRACT_REVIEW_PACKAGE_CONFLICT(5112, "客户端审查包哈希与服务端不一致"),
    CONTRACT_REVISION_OVERLAP_CONFLICT(5113, "修订区间冲突，禁止签核"),
    CONTRACT_DOCUMENT_TYPE_UNSUPPORTED(5120, "不是 DOCX 或 UTF-8 TXT"),
    CONTRACT_DOCUMENT_TOO_LARGE(5121, "超过服务配置上限"),
    CONTRACT_DOCUMENT_STRUCTURE_UNSUPPORTED(5122, "存在无法可靠映射的非空结构"),
    CONTRACT_DOCUMENT_PARSE_FAILED(5123, "文档解析技术失败"),
    CONTRACT_PLAYBOOK_VALIDATION_FAILED(5130, "静态或黄金集门禁失败"),
    CONTRACT_PLAYBOOK_PUBLISH_CONFLICT(5131, "状态或内容哈希不允许发布"),
    CONTRACT_LEGAL_BASIS_NOT_PUBLISHABLE(5132, "法条快照未复核或哈希已变化"),
    CONTRACT_LEGAL_BASIS_RETIRE_CONFLICT(5133, "当前状态不能退役"),
    CONTRACT_LEGAL_BASIS_REVIEW_CONFLICT(5134, "法条复核时状态或内容哈希冲突"),
    CONTRACT_PLAYBOOK_SCOPE_MISMATCH(5135, "配置与事项合同类型、立场或口径不匹配"),
    CONTRACT_REVIEW_EXECUTION_FAILED(5140, "审查阶段执行失败"),
    CONTRACT_MODEL_UNAVAILABLE(5141, "必需模型不可用"),
    CONTRACT_RED_LINE_ACK_REQUIRED(5150, "未确认仍开放的红线"),
    CONTRACT_SIGN_OFF_CONFLICT(5151, "签核并发、重复或状态冲突"),
    CONTRACT_EXPORT_NOT_READY(5152, "审查未签核或导出条件不满足");

    /** 放进 Result.code 的数字。 */
    private final int code;
    /** 给调用方看的说明。 */
    private final String message;

    ErrorCode(int code, String message) {
        this.code = code;
        this.message = message;
    }

    public int getCode() {
        return code;
    }

    public String getMessage() {
        return message;
    }
}
