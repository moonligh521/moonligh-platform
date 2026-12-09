package com.moonligh.consult.framework.runtime.contract;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/** 领域静态注册阶段码，禁止前端自由传入。 */
public final class StageCodeRegistry {

    private static final Set<String> CODES = ConcurrentHashMap.newKeySet();

    private StageCodeRegistry() {}

    public static void register(String stageCode) {
        if (stageCode == null || stageCode.isBlank()) {
            throw new IllegalArgumentException("stageCode is required");
        }
        CODES.add(stageCode);
    }

    public static void requireKnown(String stageCode) {
        if (stageCode == null || !CODES.contains(stageCode)) {
            throw new IllegalArgumentException("unknown stageCode: " + stageCode);
        }
    }

    public static void clearForTest() {
        CODES.clear();
    }
}
