package com.henu.exam.dashboard;

import java.util.Map;

import com.henu.exam.common.ApiResult;
import com.henu.exam.common.BusinessException;
import com.henu.exam.common.SessionUtils;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/teacher/dashboard")
public class DashboardController {

    private final DashboardService dashboardService;

    public DashboardController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @GetMapping
    public ApiResult<Map<String, Object>> overview(@RequestParam(defaultValue = "7") int days,
                                                   @RequestParam(required = false) String sclass,
                                                   HttpServletRequest http) {
        Long userId = SessionUtils.userId(http);
        if (userId == null) {
            throw new BusinessException(401, "未登录");
        }
        return ApiResult.ok(dashboardService.overview(userId, SessionUtils.isAdmin(http), days, sclass));
    }
}
