package com.flashmall.gateway.filter;

import com.alibaba.fastjson2.JSON;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/**
 * 全局鉴权过滤器
 * 
 * 流程：
 * 1. 检查请求路径是否需要鉴权（白名单跳过）
 * 2. 从 Header 提取 JWT Token
 * 3. 验证 Token 有效性
 * 4. 将用户信息注入到请求 Header 传递给下游服务
 */
@Slf4j
@Component
public class AuthGlobalFilter implements GlobalFilter, Ordered {

    // 白名单路径（不需要鉴权）
    private static final Map<String, String> WHITE_LIST = new HashMap<>();
    static {
        WHITE_LIST.put("/api/user/login", "POST");
        WHITE_LIST.put("/api/user/register", "POST");
        WHITE_LIST.put("/api/product/list", "GET");
        WHITE_LIST.put("/api/product/detail", "GET");
        WHITE_LIST.put("/actuator", "GET");
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerHttpRequest request = exchange.getRequest();
        String path = request.getURI().getPath();
        String method = request.getMethod().name();

        // 1. 白名单放行
        if (isWhiteList(path, method)) {
            return chain.filter(exchange);
        }

        // 2. 提取 Token
        String token = request.getHeaders().getFirst("Authorization");
        if (token == null || token.isEmpty()) {
            return unauthorized(exchange, "缺少认证令牌");
        }

        // 去掉 Bearer 前缀
        if (token.startsWith("Bearer ")) {
            token = token.substring(7);
        }

        // 3. 验证 Token（简化版：实际用 JWT 库验证）
        try {
            Map<String, Object> userInfo = parseAndValidateToken(token);
            
            // 4. 将用户信息注入 Header 传递给下游服务
            ServerHttpRequest modifiedRequest = request.mutate()
                    .header("X-User-Id", String.valueOf(userInfo.get("userId")))
                    .header("X-User-Name", String.valueOf(userInfo.get("username")))
                    .build();

            return chain.filter(exchange.mutate().request(modifiedRequest).build());

        } catch (Exception e) {
            log.warn("[鉴权] Token验证失败: {}", e.getMessage());
            return unauthorized(exchange, "认证失败");
        }
    }

    private boolean isWhiteList(String path, String method) {
        return WHITE_LIST.entrySet().stream()
                .anyMatch(e -> path.startsWith(e.getKey()) && e.getValue().equals(method));
    }

    private Map<String, Object> parseAndValidateToken(String token) {
        // ===== 实际项目中应使用 JJWT 或 Nimbus JOSE + JWT 库 =====
        // import io.jsonwebtoken.Jwts;
        // Claims claims = Jwts.parserBuilder()
        //         .setSigningKey(key)
        //         .build()
        //         .parseClaimsJws(token)
        //         .getBody();
        // return claims;

        // 简化版：假设 token 格式为 userId_username
        String[] parts = token.split("_");
        if (parts.length < 2) {
            throw new RuntimeException("Invalid token format");
        }

        Map<String, Object> result = new HashMap<>();
        result.put("userId", Long.parseLong(parts[0]));
        result.put("username", parts[1]);
        return result;
    }

    private Mono<Void> unauthorized(ServerWebExchange exchange, String message) {
        ServerHttpResponse response = exchange.getResponse();
        response.setStatusCode(HttpStatus.UNAUTHORIZED);
        response.getHeaders().add("Content-Type", "application/json;charset=UTF-8");

        Map<String, Object> body = new HashMap<>();
        body.put("code", 401);
        body.put("message", message);

        byte[] bytes = JSON.toJSONString(body).getBytes(StandardCharsets.UTF_8);
        DataBuffer buffer = response.bufferFactory().wrap(bytes);
        return response.writeWith(Mono.just(buffer));
    }

    @Override
    public int getOrder() {
        return -100; // 优先级最高，最先执行
    }
}
