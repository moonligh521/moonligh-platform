package com.moonligh.consult.framework;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;

import org.springframework.http.MediaType;
import org.springframework.web.filter.OncePerRequestFilter;

import com.fasterxml.jackson.databind.ObjectMapper;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * 写接口强制校验 Idempotency-Key。路径范围由 {@link IdempotencyKeyProperties} 配置。
 */
public class IdempotencyKeyFilter extends OncePerRequestFilter {

    /** 幂等键请求头。 */
    public static final String HEADER = "Idempotency-Key";

    private static final Set<String> WRITE_METHODS = Set.of("POST", "PUT", "PATCH", "DELETE");

    private final IdempotencyKeyProperties properties;
    private final ObjectMapper objectMapper;

    public IdempotencyKeyFilter(IdempotencyKeyProperties properties) {
        this(properties, new ObjectMapper());
    }

    public IdempotencyKeyFilter(IdempotencyKeyProperties properties, ObjectMapper objectMapper) {
        this.properties = Objects.requireNonNull(properties, "properties");
        this.objectMapper = Objects.requireNonNull(objectMapper, "objectMapper");
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        if (!properties.isEnabled()) {
            return true;
        }
        String method = request.getMethod();
        if (method == null || !WRITE_METHODS.contains(method.toUpperCase(Locale.ROOT))) {
            return true;
        }
        String path = request.getRequestURI();
        if (path == null || properties.getPathPrefixes().isEmpty()) {
            return true;
        }
        boolean matched = false;
        for (String prefix : properties.getPathPrefixes()) {
            if (prefix != null && !prefix.isBlank() && path.startsWith(prefix)) {
                matched = true;
                break;
            }
        }
        if (!matched) {
            return true;
        }
        for (String exclude : properties.getExcludePrefixes()) {
            if (exclude != null && !exclude.isBlank() && path.startsWith(exclude)) {
                return true;
            }
        }
        return false;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        String key = request.getHeader(HEADER);
        int min = Math.max(1, properties.getMinLength());
        int max = Math.max(min, properties.getMaxLength());
        if (key == null || key.isBlank() || key.length() < min || key.length() > max) {
            response.setStatus(HttpServletResponse.SC_OK);
            response.setCharacterEncoding(StandardCharsets.UTF_8.name());
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            Result<Void> body = Result.fail(ErrorCode.PARAM_MISSING.getCode(), "缺少或非法 Idempotency-Key");
            objectMapper.writeValue(response.getWriter(), body);
            return;
        }
        filterChain.doFilter(request, response);
    }
}
