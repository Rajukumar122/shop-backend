package com.raju.gateway;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.Test;
import org.springframework.cloud.gateway.filter.GatewayFilter;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.data.redis.core.ReactiveRedisTemplate;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ServerWebExchange;

import com.raju.gateway.security.GlobalGatewaySecurityFilter;
import com.raju.gateway.security.JwtAuthGatewayFilterFactory;
import com.raju.gateway.security.JwtService;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import reactor.core.publisher.Mono;

class GlobalGatewaySecurityFilterTest {

    @Test
    void blocksAllInternalRoutesExternallyWithForbidden() {
        GlobalGatewaySecurityFilter filter = new GlobalGatewaySecurityFilter();
        ReflectionTestUtils.setField(filter, "gatewaySecret", "gw-secret-value");

        String[] internalPaths = {
            "/product/internal/stock/deduct",
            "/product/internal/stock/restore",
            "/billing/internal/status",
            "/auth/internal/user/profile",
            "/user/internal/info",
            "/v1/internal/health"
        };

        for (String path : internalPaths) {
            MockServerWebExchange exchange = MockServerWebExchange.from(MockServerHttpRequest.post(path).build());
            AtomicReference<Boolean> forwarded = new AtomicReference<>(false);
            GatewayFilterChain chain = ex -> {
                forwarded.set(true);
                return Mono.empty();
            };

            filter.filter(exchange, chain).block();
            assertEquals(HttpStatus.FORBIDDEN, exchange.getResponse().getStatusCode(), "Expected 403 for " + path);
            assertFalse(forwarded.get(), "Internal path should not be forwarded: " + path);
        }
    }

    @Test
    void stripsClientSpoofedHeadersAndInjectsGatewaySecret() {
        GlobalGatewaySecurityFilter filter = new GlobalGatewaySecurityFilter();
        ReflectionTestUtils.setField(filter, "gatewaySecret", "gw-secret-value");

        MockServerHttpRequest req = MockServerHttpRequest.get("/product/stock/summary")
            .header("X-Gateway-Auth", "verified")
            .header("X-Gateway-Secret", "forged")
            .header("X-Internal-Secret", "forged-int")
            .header("X-Roles", "ADMIN")
            .header("X-User-Email", "attacker@evil.com")
            .build();
        MockServerWebExchange exchange = MockServerWebExchange.from(req);

        AtomicReference<ServerWebExchange> forwarded = new AtomicReference<>();
        GatewayFilterChain chain = ex -> {
            forwarded.set(ex);
            return Mono.empty();
        };

        filter.filter(exchange, chain).block();

        ServerWebExchange out = forwarded.get();
        assertNotNull(out);
        assertEquals("gw-secret-value", out.getRequest().getHeaders().getFirst("X-Gateway-Secret"));
        assertNull(out.getRequest().getHeaders().getFirst("X-Gateway-Auth"));
        assertNull(out.getRequest().getHeaders().getFirst("X-Internal-Secret"));
        assertNull(out.getRequest().getHeaders().getFirst("X-Roles"));
        assertNull(out.getRequest().getHeaders().getFirst("X-User-Email"));
    }

    @SuppressWarnings("unchecked")
    @Test
    void jwtFilter_activatesRedisCooldownOnFailureAndBlocksBlacklistedToken() {
        JwtService jwtService = mock(JwtService.class);
        ReactiveRedisTemplate<String, String> redisTemplate = mock(ReactiveRedisTemplate.class);
        Claims claims = Jwts.claims();
        claims.setId("jti-123");
        claims.setSubject("7");
        claims.setIssuer("maithilart");
        claims.put("email", "cashier@shop.in");
        claims.put("fullName", "Cashier");
        claims.put("roles", "CASHIER");
        when(jwtService.validateAndGetClaims("valid-token")).thenReturn(claims);
        when(redisTemplate.hasKey("jti-123"))
            .thenReturn(Mono.error(new RuntimeException("Redis connection refused")));

        JwtAuthGatewayFilterFactory factory = new JwtAuthGatewayFilterFactory(jwtService, redisTemplate);
        GatewayFilter filter = factory.apply(new JwtAuthGatewayFilterFactory.Config());

        // First call: Redis errors -> fail-open, forwards request, arms 30s cooldown
        AtomicReference<ServerWebExchange> forwardedFirst = new AtomicReference<>();
        MockServerWebExchange firstExchange = MockServerWebExchange.from(
            MockServerHttpRequest.get("/billing/orders").header(HttpHeaders.AUTHORIZATION, "Bearer valid-token").build()
        );
        filter.filter(firstExchange, ex -> {
            forwardedFirst.set(ex);
            return Mono.empty();
        }).block();
        assertNotNull(forwardedFirst.get());
        assertEquals("verified", forwardedFirst.get().getRequest().getHeaders().getFirst("X-Gateway-Auth"));

        // Second call within cooldown window: Redis should NOT be queried again
        AtomicReference<ServerWebExchange> forwardedSecond = new AtomicReference<>();
        MockServerWebExchange secondExchange = MockServerWebExchange.from(
            MockServerHttpRequest.get("/billing/orders").header(HttpHeaders.AUTHORIZATION, "Bearer valid-token").build()
        );
        filter.filter(secondExchange, ex -> {
            forwardedSecond.set(ex);
            return Mono.empty();
        }).block();
        assertNotNull(forwardedSecond.get());
        verify(redisTemplate, times(1)).hasKey("jti-123");

        // Fresh filter instance with Redis returning true -> 401 UNAUTHORIZED
        ReactiveRedisTemplate<String, String> healthyRedis = mock(ReactiveRedisTemplate.class);
        when(healthyRedis.hasKey("jti-123")).thenReturn(Mono.just(true));
        JwtAuthGatewayFilterFactory healthyFactory = new JwtAuthGatewayFilterFactory(jwtService, healthyRedis);
        GatewayFilter healthyFilter = healthyFactory.apply(new JwtAuthGatewayFilterFactory.Config());
        MockServerWebExchange blockedExchange = MockServerWebExchange.from(
            MockServerHttpRequest.get("/billing/orders").header(HttpHeaders.AUTHORIZATION, "Bearer valid-token").build()
        );
        healthyFilter.filter(blockedExchange, ex -> Mono.empty()).block();
        assertEquals(HttpStatus.UNAUTHORIZED, blockedExchange.getResponse().getStatusCode());
    }
}
