package com.moonligh.consult.framework.runtime.contract;

/**
 * 通用来源引用。不承载法律 Fact / AuthorityRef / Evidence 语义。
 */
public record SourceRef(
        String sourceSystem,
        String objectId,
        String version,
        String anchor,
        String hash,
        String confidence,
        String accessLevel) {}
