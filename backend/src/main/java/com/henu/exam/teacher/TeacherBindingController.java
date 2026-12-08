package com.henu.exam.teacher;

import java.util.List;
import java.util.Map;

import com.henu.exam.audit.AuditService;
import com.henu.exam.common.ApiResult;
import com.henu.exam.common.BusinessException;
import com.henu.exam.common.SessionUtils;
import com.henu.exam.exam.ExamService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/teacher/exams/{examId}/bindings")
public class TeacherBindingController {

    private final TeacherBindingService bindingService;
    private final ExamService examService;
    private final AuditService auditService;

    public TeacherBindingController(TeacherBindingService bindingService, ExamService examService,
                                    AuditService auditService) {
        this.bindingService = bindingService;
        this.examService = examService;
        this.auditService = auditService;
    }

    private Long uid(HttpServletRequest http) {
        Long id = SessionUtils.userId(http);
        if (id == null) {
            throw new BusinessException(401, "未登录");
        }
        return id;
    }

    @GetMapping
    public ApiResult<List<Map<String, Object>>> list(@PathVariable Long examId,
                                                     HttpServletRequest http) {
        examService.getOwned(examId, uid(http), SessionUtils.isAdmin(http));
        return ApiResult.ok(bindingService.list(examId));
    }

    @DeleteMapping("/{studentId}")
    public ApiResult<Void> unlockStudent(@PathVariable Long examId, @PathVariable Long studentId,
                                         HttpServletRequest http) {
        examService.getOwned(examId, uid(http), SessionUtils.isAdmin(http));
        bindingService.unlockByStudent(examId, studentId);
        auditService.log(http, uid(http), SessionUtils.role(http), "UNLOCK_STUDENT",
                String.valueOf(examId), "studentId=" + studentId);
        return ApiResult.ok();
    }

    @DeleteMapping("/ip/{ip}")
    public ApiResult<Void> unlockIp(@PathVariable Long examId, @PathVariable String ip,
                                    HttpServletRequest http) {
        examService.getOwned(examId, uid(http), SessionUtils.isAdmin(http));
        bindingService.unlockByIp(examId, ip);
        auditService.log(http, uid(http), SessionUtils.role(http), "UNLOCK_IP",
                String.valueOf(examId), ip);
        return ApiResult.ok();
    }

    @PostMapping("/clear")
    public ApiResult<Void> clear(@PathVariable Long examId, HttpServletRequest http) {
        examService.getOwned(examId, uid(http), SessionUtils.isAdmin(http));
        bindingService.clear(examId);
        auditService.log(http, uid(http), SessionUtils.role(http), "UNLOCK_CLEAR",
                String.valueOf(examId), null);
        return ApiResult.ok();
    }
}
