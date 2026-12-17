package com.moonligh.consult.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.util.concurrent.atomic.AtomicBoolean;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import com.moonligh.consult.framework.ErrorCode;

import jakarta.servlet.FilterChain;

/** 合同审查要求 JWT 时，裸账号头不能读接口。 */
class AccountAuthFilterTest {

    private static final String SECRET = "consult-dev-jwt-secret-key-32bytes!";

    @Test
    void accountHeaderAloneCannotPassWhenBearerIsRequired() throws Exception {
        ConsultAuthProperties properties = new ConsultAuthProperties();
        properties.setRequireBearer(true);
        AccountAuthFilter filter = new AccountAuthFilter(
                new AuthTokens(SECRET, Duration.ofHours(1)), properties);
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/contract-review/matters/1");
        request.addHeader(AuthTokens.ACCOUNT_HEADER, "acct-spoof");
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicBoolean passed = new AtomicBoolean(false);
        FilterChain chain = (req, res) -> passed.set(true);

        filter.doFilter(request, response, chain);

        assertFalse(passed.get());
        assertTrue(response.getContentAsString().contains(String.valueOf(ErrorCode.LOGIN_REQUIRED.getCode())));
    }

    @Test
    void validBearerStillPasses() throws Exception {
        ConsultAuthProperties properties = new ConsultAuthProperties();
        properties.setRequireBearer(true);
        AuthTokens tokens = new AuthTokens(SECRET, Duration.ofHours(1));
        AccountAuthFilter filter = new AccountAuthFilter(tokens, properties);
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/contract-review/matters/1");
        request.addHeader(AuthTokens.HEADER, AuthTokens.BEARER + tokens.issue("acct-ok", "", AuthPrincipal.PATIENT));
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicBoolean passed = new AtomicBoolean(false);
        FilterChain chain = (req, res) -> passed.set(true);

        filter.doFilter(request, response, chain);

        assertTrue(passed.get());
        assertEquals("acct-ok", AccountIds.of(request));
    }

    @Test
    void headerStillWorksWhenBearerIsNotRequired() throws Exception {
        ConsultAuthProperties properties = new ConsultAuthProperties();
        AccountAuthFilter filter = new AccountAuthFilter(
                new AuthTokens(SECRET, Duration.ofHours(1)), properties);
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/triage/sessions");
        request.addHeader(AuthTokens.ACCOUNT_HEADER, "acct-triage");
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicBoolean passed = new AtomicBoolean(false);
        FilterChain chain = (req, res) -> passed.set(true);

        filter.doFilter(request, response, chain);

        assertTrue(passed.get());
        assertEquals("acct-triage", AccountIds.of(request));
    }
}
