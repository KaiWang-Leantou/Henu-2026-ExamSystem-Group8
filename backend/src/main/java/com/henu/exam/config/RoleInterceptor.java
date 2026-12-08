package com.henu.exam.config;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;

import com.henu.exam.common.SessionKeys;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * 角色拦截：/api/admin/** 仅管理员，/api/teacher/** 教师或管理员，/api/student/** 学生。
 *
 * 管理员可以走教师接口（管理员本身也是教师账号），反之不行。
 */
public class RoleInterceptor implements HandlerInterceptor {

    private final List<String> allowedRoles;

    public RoleInterceptor(String... allowedRoles) {
        this.allowedRoles = Arrays.asList(allowedRoles);
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws Exception {
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }
        HttpSession session = request.getSession(false);
        String role = session == null ? null : (String) session.getAttribute(SessionKeys.ROLE);
        if (role != null && allowedRoles.contains(role)) {
            return true;
        }
        response.setStatus(HttpStatus.FORBIDDEN.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.getWriter().write("{\"code\":403,\"message\":\"无权访问\",\"data\":null}");
        return false;
    }
}
