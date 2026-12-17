package com.moonligh.consult.framework;

import java.util.ArrayList;
import java.util.List;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 写接口 Idempotency-Key 校验配置。各业务仓只配路径前缀，不再各自复制过滤器。
 */
@ConfigurationProperties(prefix = "moonligh.idempotency")
public class IdempotencyKeyProperties {

    /** 是否启用过滤器。 */
    private boolean enabled;

    /** 需要校验的路径前缀，例如 /api/report/。 */
    private List<String> pathPrefixes = new ArrayList<>();

    /** 前缀匹配后仍跳过的路径，例如 /api/nutrition/agent/。 */
    private List<String> excludePrefixes = new ArrayList<>();

    /** 最小长度；默认 1，空白键仍拒绝。 */
    private int minLength = 1;

    /** 最大长度；报告/营养历史约定 64，合同审查可用 128。 */
    private int maxLength = 64;

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public List<String> getPathPrefixes() {
        return pathPrefixes;
    }

    public void setPathPrefixes(List<String> pathPrefixes) {
        this.pathPrefixes = pathPrefixes == null ? new ArrayList<>() : pathPrefixes;
    }

    public List<String> getExcludePrefixes() {
        return excludePrefixes;
    }

    public void setExcludePrefixes(List<String> excludePrefixes) {
        this.excludePrefixes = excludePrefixes == null ? new ArrayList<>() : excludePrefixes;
    }

    public int getMinLength() {
        return minLength;
    }

    public void setMinLength(int minLength) {
        this.minLength = minLength;
    }

    public int getMaxLength() {
        return maxLength;
    }

    public void setMaxLength(int maxLength) {
        this.maxLength = maxLength;
    }

    /**
     * 测试或手工装配时快速构造已启用的配置。
     *
     * @param pathPrefixes 路径前缀
     * @return 已启用配置
     */
    public static IdempotencyKeyProperties of(String... pathPrefixes) {
        IdempotencyKeyProperties properties = new IdempotencyKeyProperties();
        properties.setEnabled(true);
        properties.setPathPrefixes(pathPrefixes == null ? List.of() : List.of(pathPrefixes));
        return properties;
    }
}
