package com.henu.exam.notify;

import com.henu.exam.common.BusinessException;
import com.henu.exam.common.SessionUtils;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@RestController
@RequestMapping("/api/notify")
public class NotificationController {

    private final NotificationService notificationService;

    public NotificationController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @GetMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter stream(HttpServletRequest request, HttpServletResponse response) {
        String role = SessionUtils.role(request);
        Long userId = SessionUtils.userId(request);
        if (role == null || userId == null) {
            throw new BusinessException(401, "未登录");
        }
        // 关闭代理缓冲，保证事件实时到达
        response.setHeader("Cache-Control", "no-cache");
        response.setHeader("X-Accel-Buffering", "no");
        return notificationService.subscribe(role, userId, SessionUtils.userName(request));
    }

    @GetMapping("/online")
    public Integer online() {
        return notificationService.count();
    }
}
