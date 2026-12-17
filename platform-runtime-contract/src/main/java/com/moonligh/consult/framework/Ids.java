package com.moonligh.consult.framework;

import java.util.UUID;

/**
 * ID 工具。Trace 仍用标准 UUID；业务紧凑 ID 用去横杠形式。
 */
public final class Ids {

    private Ids() {
    }

    /**
     * 生成去横杠的 UUID 字符串。
     *
     * @return 32 位十六进制
     */
    public static String newCompact() {
        return UUID.randomUUID().toString().replace("-", "");
    }

    /**
     * 生成标准 UUID 字符串，供 Trace 等场景使用。
     *
     * @return 带横杠的 UUID
     */
    public static String newUuid() {
        return UUID.randomUUID().toString();
    }
}
