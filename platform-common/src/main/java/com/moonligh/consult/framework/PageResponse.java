package com.moonligh.consult.framework;

import java.util.List;
import java.util.Objects;

/**
 * 全系列通用分页响应。业务列表项仍由各仓自己的 DTO 承载，本类型只统一外壳。
 *
 * @param total 总条数
 * @param page 页码，从 1 开始
 * @param size 每页大小
 * @param items 当前页数据
 * @param <T> 列表元素类型
 */
public record PageResponse<T>(
        long total,
        int page,
        int size,
        List<T> items) {

    public PageResponse {
        if (page < 1) {
            throw new IllegalArgumentException("page 必须从 1 开始");
        }
        if (size < 1) {
            throw new IllegalArgumentException("size 必须大于 0");
        }
        if (total < 0) {
            throw new IllegalArgumentException("total 不能为负数");
        }
        items = List.copyOf(Objects.requireNonNull(items, "items 不能为空"));
    }

    /**
     * 是否还有下一页。
     *
     * @return 还有下一页时为 true
     */
    public boolean hasNext() {
        return (long) page * (long) size < total;
    }

    /**
     * 构造分页结果；items 为空时传 {@link List#of()}。
     *
     * @param total 总条数
     * @param page 页码
     * @param size 每页大小
     * @param items 当前页
     * @param <T> 元素类型
     * @return 分页对象
     */
    public static <T> PageResponse<T> of(long total, int page, int size, List<T> items) {
        return new PageResponse<>(total, page, size, items == null ? List.of() : items);
    }
}
