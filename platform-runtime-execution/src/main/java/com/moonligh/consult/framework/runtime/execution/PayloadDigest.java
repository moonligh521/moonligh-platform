package com.moonligh.consult.framework.runtime.execution;

import com.moonligh.consult.framework.Digests;

/**
 * 执行载荷摘要。委托 {@link Digests#sha256HexNullDelimited(String...)}，保持 0x00 分隔语义。
 */
public final class PayloadDigest {

    private PayloadDigest() {}

    public static String sha256(String... parts) {
        return Digests.sha256HexNullDelimited(parts);
    }
}
