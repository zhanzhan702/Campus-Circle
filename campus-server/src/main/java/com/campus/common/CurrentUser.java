package com.campus.common;

import com.campus.security.LoginUser;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

/**
 * 当前登录用户工具类。
 */
public final class CurrentUser {

    private CurrentUser() {
    }

    public static LoginUser get() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof LoginUser loginUser) {
            return loginUser;
        }
        return null;
    }

    public static LoginUser require() {
        LoginUser user = get();
        if (user == null) {
            throw new ApiException(401, "请先登录");
        }
        return user;
    }

    public static Long requireId() {
        return require().id();
    }

    public static LoginUser requireAdmin() {
        LoginUser user = require();
        if (!"admin".equals(user.role())) {
            throw new ApiException(403, "需要管理员权限");
        }
        return user;
    }

    public static LoginUser requireTeacherOrAdmin() {
        LoginUser user = require();
        if (!"teacher".equals(user.role()) && !"admin".equals(user.role())) {
            throw new ApiException(403, "需要教师或管理员权限");
        }
        return user;
    }

    public static boolean isAdmin() {
        LoginUser user = get();
        return user != null && "admin".equals(user.role());
    }

    public static boolean isTeacherOrAdmin() {
        LoginUser user = get();
        return user != null && ("teacher".equals(user.role()) || "admin".equals(user.role()));
    }
}
