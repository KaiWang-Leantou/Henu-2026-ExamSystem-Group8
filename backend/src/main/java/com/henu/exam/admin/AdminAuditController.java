package com.henu.exam.admin;

import com.henu.exam.audit.AuditService;
import com.henu.exam.common.ApiResult;
import com.henu.exam.common.PageResult;
import com.henu.exam.entity.AuditLog;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/audit")
public class AdminAuditController {

    private final AuditService auditService;

    public AdminAuditController(AuditService auditService) {
        this.auditService = auditService;
    }

    @GetMapping
    public ApiResult<PageResult<AuditLog>> page(@RequestParam(defaultValue = "1") int page,
                                                @RequestParam(defaultValue = "20") int size,
                                                @RequestParam(required = false) String action) {
        return ApiResult.ok(auditService.page(page, size, action));
    }
}
