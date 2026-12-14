package com.campus.security;

/**
 * 认证通过后放入 SecurityContext 的登录用户信息。
 */
public record LoginUser(Long id, String account, String role) {
}
