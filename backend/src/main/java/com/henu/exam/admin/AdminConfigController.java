package com.henu.exam.admin;

import java.util.List;
import java.util.Map;

import com.henu.exam.admin.dto.ConfigItem;
import com.henu.exam.audit.AuditService;
import com.henu.exam.common.ApiResult;
import com.henu.exam.common.SessionUtils;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/config")
public class AdminConfigController {

    private final AdminConfigService service;
    private final AuditService auditService;

    public AdminConfigController(AdminConfigService service, AuditService auditService) {
        this.service = service;
        this.auditService = auditService;
    }

    @GetMapping
    public ApiResult<List<ConfigItem>> list() {
        return ApiResult.ok(service.list());
    }

    @PutMapping
    public ApiResult<Void> update(@RequestBody Map<String, String> values, HttpServletRequest http) {
        service.update(values);
        auditService.log(http, SessionUtils.userId(http), SessionUtils.role(http),
                "CONFIG_UPDATE", null, values.toString());
        return ApiResult.ok();
    }
}
