package com.henu.exam.controller;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.TimeZone;

import com.henu.exam.common.ApiResult;
import com.henu.exam.common.IpUtils;
import com.henu.exam.config.IpBindingProperties;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 健康检查 / 联调探针。
 * 前端骨架页调用它，用来验证：时区、客户端 IP 提取、配置绑定 三件事是否正常。
 */
@RestController
@RequestMapping("/api")
public class HealthController {

    private final IpBindingProperties ipBindingProperties;

    public HealthController(IpBindingProperties ipBindingProperties) {
        this.ipBindingProperties = ipBindingProperties;
    }

    @GetMapping("/ping")
    public ApiResult<Map<String, Object>> ping(HttpServletRequest request) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("app", "exam-backend");
        data.put("time", LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
        data.put("zone", TimeZone.getDefault().getID());
        data.put("clientIp", IpUtils.getClientIp(request));
        data.put("ipBindingEnabled", ipBindingProperties.isEnabled());
        data.put("ipBindingMode", ipBindingProperties.getMode());
        return ApiResult.ok(data);
    }
}
