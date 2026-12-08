package com.henu.exam.student;

import java.util.List;
import java.util.Map;

import com.henu.exam.audit.AuditService;
import com.henu.exam.common.ApiResult;
import com.henu.exam.common.SessionUtils;
import com.henu.exam.student.dto.AnswerSaveRequest;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/student")
public class StudentAnswerController {

    private final StudentAnswerService answerService;
    private final AuditService auditService;

    public StudentAnswerController(StudentAnswerService answerService, AuditService auditService) {
        this.answerService = answerService;
        this.auditService = auditService;
    }

    @GetMapping("/questions")
    public ApiResult<Map<String, Object>> paper(HttpServletRequest http) {
        return ApiResult.ok(answerService.paper(http));
    }

    @GetMapping("/answers")
    public ApiResult<Map<String, Object>> answers(HttpServletRequest http) {
        return ApiResult.ok(answerService.myAnswers(http));
    }

    @PutMapping("/answers/{questionId}")
    public ApiResult<Void> save(@PathVariable Long questionId,
                                @Valid @RequestBody AnswerSaveRequest request,
                                HttpServletRequest http) {
        answerService.save(http, questionId, request.getAnswers());
        return ApiResult.ok();
    }

    @PostMapping("/submit")
    public ApiResult<Map<String, Object>> submit(HttpServletRequest http) {
        Map<String, Object> data = answerService.submit(http);
        auditService.log(http, SessionUtils.userId(http), SessionUtils.role(http),
                "ANSWER_SUBMIT", null, "交卷");
        return ApiResult.ok(data);
    }
}
