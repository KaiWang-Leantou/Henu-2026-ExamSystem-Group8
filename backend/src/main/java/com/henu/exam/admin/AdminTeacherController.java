package com.henu.exam.admin;

import com.henu.exam.admin.dto.PasswordResetResult;
import com.henu.exam.admin.dto.TeacherCreateRequest;
import com.henu.exam.admin.dto.TeacherUpdateRequest;
import com.henu.exam.admin.dto.TeacherVO;
import com.henu.exam.audit.AuditService;
import com.henu.exam.common.ApiResult;
import com.henu.exam.common.PageResult;
import com.henu.exam.common.SessionUtils;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/teachers")
public class AdminTeacherController {

    private final AdminTeacherService service;
    private final AuditService auditService;

    public AdminTeacherController(AdminTeacherService service, AuditService auditService) {
        this.service = service;
        this.auditService = auditService;
    }

    @GetMapping
    public ApiResult<PageResult<TeacherVO>> page(@RequestParam(defaultValue = "1") int page,
                                                 @RequestParam(defaultValue = "20") int size,
                                                 @RequestParam(required = false) String keyword) {
        return ApiResult.ok(service.page(page, size, keyword));
    }

    @PostMapping
    public ApiResult<PasswordResetResult> create(@Valid @RequestBody TeacherCreateRequest request,
                                                 HttpServletRequest http) {
        PasswordResetResult result = service.create(request);
        auditService.log(http, SessionUtils.userId(http), SessionUtils.role(http),
                "TEACHER_CREATE", result.getTname(), "新增教师");
        return ApiResult.ok(result);
    }

    @PutMapping("/{id}")
    public ApiResult<Void> update(@PathVariable Long id,
                                  @Valid @RequestBody TeacherUpdateRequest request,
                                  HttpServletRequest http) {
        service.update(id, request);
        auditService.log(http, SessionUtils.userId(http), SessionUtils.role(http),
                "TEACHER_UPDATE", String.valueOf(id), "修改教师");
        return ApiResult.ok();
    }

    @DeleteMapping("/{id}")
    public ApiResult<Void> delete(@PathVariable Long id, HttpServletRequest http) {
        service.delete(id, SessionUtils.userId(http));
        auditService.log(http, SessionUtils.userId(http), SessionUtils.role(http),
                "TEACHER_DELETE", String.valueOf(id), "删除教师");
        return ApiResult.ok();
    }

    @PostMapping("/{id}/password/reset")
    public ApiResult<PasswordResetResult> resetPassword(@PathVariable Long id, HttpServletRequest http) {
        PasswordResetResult result = service.resetPassword(id);
        auditService.log(http, SessionUtils.userId(http), SessionUtils.role(http),
                "PASSWORD_RESET", result.getTname(), "重置口令");
        return ApiResult.ok(result);
    }
}
