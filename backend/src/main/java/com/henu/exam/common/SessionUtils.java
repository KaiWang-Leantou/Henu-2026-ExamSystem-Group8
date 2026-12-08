package com.henu.exam.common;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

/**
 * 从会话中取当前用户信息；未登录返回 null。
 */
public final class SessionUtils {

    private SessionUtils() {
    }

    public static Long userId(HttpServletRequest request) {
        Object v = attr(request, SessionKeys.USER_ID);
        return v instanceof Long ? (Long) v : null;
    }

    public static String role(HttpServletRequest request) {
        Object v = attr(request, SessionKeys.ROLE);
        return v instanceof String ? (String) v : null;
    }

    public static String userName(HttpServletRequest request) {
        Object v = attr(request, SessionKeys.USER_NAME);
        return v instanceof String ? (String) v : null;
    }

    public static boolean isAdmin(HttpServletRequest request) {
        return Roles.ADMIN.equals(role(request));
    }

    private static Object attr(HttpServletRequest request, String key) {
        HttpSession session = request.getSession(false);
        return session == null ? null : session.getAttribute(key);
    }
}
