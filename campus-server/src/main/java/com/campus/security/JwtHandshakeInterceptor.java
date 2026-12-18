package com.campus.security;

import com.campus.entity.User;
import com.campus.repository.UserRepository;
import com.campus.websocket.SocketSessionRegistry;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.socket.WebSocketHandler;
import org.springframework.web.socket.server.HandshakeInterceptor;
import org.springframework.web.util.UriComponentsBuilder;

import java.util.Map;

/**
 * WebSocket 握手鉴权：浏览器 WebSocket 不能自定义 Authorization 头，
 * 因此从查询参数 ?token=&lt;jwt&gt;（也兼容 Bearer 头）取令牌并复用 JwtUtil 校验。
 * 未携带 / 无效 / 已禁用用户的握手直接返回 401，不建立连接。
 */
@Component
public class JwtHandshakeInterceptor implements HandshakeInterceptor {

    private final JwtUtil jwtUtil;
    private final UserRepository userRepository;

    public JwtHandshakeInterceptor(JwtUtil jwtUtil, UserRepository userRepository) {
        this.jwtUtil = jwtUtil;
        this.userRepository = userRepository;
    }

    @Override
    public boolean beforeHandshake(ServerHttpRequest request, ServerHttpResponse response,
                                   WebSocketHandler wsHandler, Map<String, Object> attributes) {
        String token = UriComponentsBuilder.fromUri(request.getURI()).build()
                .getQueryParams().getFirst("token");
        if (!StringUtils.hasText(token)) {
            String header = request.getHeaders().getFirst("Authorization");
            if (StringUtils.hasText(header) && header.startsWith("Bearer ")) {
                token = header.substring("Bearer ".length()).trim();
            }
        }
        if (!StringUtils.hasText(token)) {
            response.setStatusCode(HttpStatus.UNAUTHORIZED);
            return false;
        }
        try {
            Long userId = jwtUtil.getUserId(token);
            User user = userRepository.findById(userId).orElse(null);
            if (user == null || user.getStatus() == null || user.getStatus() != 1) {
                response.setStatusCode(HttpStatus.UNAUTHORIZED);
                return false;
            }
            attributes.put(SocketSessionRegistry.ATTR_USER_ID, user.getId());
            attributes.put("role", user.getRole());
            return true;
        } catch (Exception e) {
            response.setStatusCode(HttpStatus.UNAUTHORIZED);
            return false;
        }
    }

    @Override
    public void afterHandshake(ServerHttpRequest request, ServerHttpResponse response,
                               WebSocketHandler wsHandler, Exception exception) {
        /* 无需处理 */
    }
}
