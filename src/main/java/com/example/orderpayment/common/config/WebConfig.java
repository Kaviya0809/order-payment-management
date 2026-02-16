package com.example.orderpayment.common.config;

import java.util.UUID;
import org.slf4j.MDC;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.reactive.CorsWebFilter;
import org.springframework.web.cors.reactive.UrlBasedCorsConfigurationSource;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;
import reactor.core.publisher.Mono;

@Configuration
public class WebConfig {

    @Bean
    public CorsWebFilter corsWebFilter() {
        CorsConfiguration config = new CorsConfiguration();
        config.addAllowedOrigin("http://localhost:3000");
        config.addAllowedHeader("*");
        config.addAllowedMethod("*");
        config.setAllowCredentials(true);

        UrlBasedCorsConfigurationSource source =
                new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return new CorsWebFilter(source);
    }

    @Bean
    public WebFilter loggingAndCorrelationFilter() {
        return (ServerWebExchange exchange, WebFilterChain chain) -> {
            ServerHttpRequest request = exchange.getRequest();
            String correlationId =
                    request.getHeaders().getFirst("X-Request-Id");
            if (correlationId == null || correlationId.isBlank()) {
                correlationId = UUID.randomUUID().toString();
            }

            MDC.put("correlationId", correlationId);

            long start = System.currentTimeMillis();
            String finalCorrelationId = correlationId;
            String finalCorrelationId1 = correlationId;
            return chain.filter(
                            exchange.mutate()
                                    .request(builder ->
                                            builder.header("X-Request-Id", finalCorrelationId1))
                                    .build())
                    .doOnTerminate(() -> {
                        long latency = System.currentTimeMillis() - start;
                        var path = request.getPath().value();
                        var method = request.getMethod();
                        int status = exchange.getResponse().getStatusCode() != null
                                ? exchange.getResponse().getStatusCode().value()
                                : 200;
                        // Simple log statement; Logback JSON encoder turns it into structured logs
                        org.slf4j.LoggerFactory.getLogger("http")
                                .info("method={} path={} status={} latencyMs={} correlationId={}",
                                        method, path, status, latency, finalCorrelationId);
                        MDC.clear();
                    });
        };
    }
}