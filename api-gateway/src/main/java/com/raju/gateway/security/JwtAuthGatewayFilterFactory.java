package com.raju.gateway.security;

import java.time.Duration;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cloud.gateway.filter.GatewayFilter;
import org.springframework.cloud.gateway.filter.factory.AbstractGatewayFilterFactory;
import org.springframework.data.redis.core.ReactiveRedisTemplate;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;

import io.jsonwebtoken.Claims;
import reactor.core.publisher.Mono;

@Component
// 1. AbstractGatewayFilterFactory extend karna zaroori hai
public class JwtAuthGatewayFilterFactory extends AbstractGatewayFilterFactory<JwtAuthGatewayFilterFactory.Config> {
	private static final Logger log = LoggerFactory.getLogger(JwtAuthGatewayFilterFactory.class);
	private static final long REDIS_COOLDOWN_MS = 30_000L;
	private static final Duration REDIS_TIMEOUT = Duration.ofMillis(120);
	private static final List<String> TRUSTED_HEADERS = List.of("X-Gateway-Auth", "X-Internal-Secret", "X-User-Id",
			"X-User-Email", "X-User-Full-Name", "X-Roles", "X-Token-Issuer");
	private final JwtService jwtService;
	private final ReactiveRedisTemplate<String, String> redisTemplate;
	private volatile long redisSkipUntilEpochMs = 0L;

	public JwtAuthGatewayFilterFactory(JwtService jwtService, ReactiveRedisTemplate<String, String> redisTemplate) {
		super(Config.class); // 2. Config class pass karna zaroori hai
		this.jwtService = jwtService;
		this.redisTemplate = redisTemplate;

	}

	private boolean shouldNotFilter(ServerWebExchange exchange) {
		String path = exchange.getRequest().getURI().getPath();

		// Infra / swagger ko skip
		return path.startsWith("/swagger") || path.startsWith("/v3/api-docs") || path.startsWith("/actuator");
	}

	@SuppressWarnings({ "null", "unchecked" })
	@Override
	public GatewayFilter apply(Config config) {

		log.info("Inside GatewayFilter");

		return (exchange, chain) -> {

			String path = exchange.getRequest().getURI().getPath();
			log.info("🔐 JwtAuth filter triggered for path={}", path);
			if (shouldNotFilter(exchange)) {
				return chain.filter(exchange);
			}
			ServerHttpRequest request = exchange.getRequest();
			String token = null;
			String authHeader = request.getHeaders().getFirst(HttpHeaders.AUTHORIZATION);

			if (authHeader != null && authHeader.startsWith("Bearer ")) {
				token = authHeader.substring(7);
			}
			if (token == null && request.getCookies().getFirst("accessToken") != null) {
				token = request.getCookies().getFirst("accessToken").getValue();
			}

			if (token == null) {
				log.info("No token found in Header or Cookie");
				return unauthorized(exchange);
			}

			final String finalToken = token;
			final Claims claims;
			final String jti;

			try {
				claims = jwtService.validateAndGetClaims(finalToken);
				jti = claims.getId();
			} catch (Exception e) {
				log.info("Invalid JWT received. Rejecting request.");
				return unauthorized(exchange);
			}

			if (jti == null || jti.isBlank()) {
				log.info("JWT missing jti. Rejecting request.");
				return unauthorized(exchange);
			}

			Mono<Boolean> blacklistCheck;
			if (System.currentTimeMillis() < redisSkipUntilEpochMs) {
				blacklistCheck = Mono.just(false);
			} else {
				blacklistCheck = redisTemplate.hasKey(jti)
						.timeout(REDIS_TIMEOUT)
						.onErrorResume(ex -> {
							redisSkipUntilEpochMs = System.currentTimeMillis() + REDIS_COOLDOWN_MS;
							log.warn("Redis unavailable ({}). Skipping blacklist checks for {} ms.", ex.getMessage(), REDIS_COOLDOWN_MS);
							return Mono.just(false);
						});
			}

			return blacklistCheck.flatMap(isBlacklisted -> {

				// 2. Agar blacklisted hai, toh yahi se bahar nikal jao
				if (isBlacklisted != null && isBlacklisted) {
					return unauthorized(exchange);
				}

				try {
					// Builder banake production headers set karo
					ServerHttpRequest.Builder builder = request.mutate();
					builder.headers(headers -> TRUSTED_HEADERS.forEach(headers::remove));

					builder.header("X-Gateway-Auth", "verified");
					builder.header("X-User-Id", claims.getSubject());
					builder.header("X-User-Email", claims.get("email", String.class));
					builder.header("X-User-Full-Name", claims.get("fullName", String.class));
					builder.header("X-Token-Issuer", claims.getIssuer());
					// builder.header("X-Trace-Id", UUID.randomUUID().toString());
					builder.header("X-Roles", claims.get("roles", String.class));

					return chain.filter(exchange.mutate().request(builder.build()).build());

				} catch (Exception e) {
					return unauthorized(exchange);
				}

			});
		};
	}

	private Mono<Void> unauthorized(ServerWebExchange exchange) {
		exchange.getResponse().setStatusCode(HttpStatus.UNAUTHORIZED);
		return exchange.getResponse().setComplete();
	}

	public static class Config {
		// Ise khaali chhod sakte hain
	}
}
