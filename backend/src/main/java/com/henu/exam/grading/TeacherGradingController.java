package com.henu.exam.grading;

import java.io.IOException;
import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.henu.exam.audit.AuditService;
import com.henu.exam.common.ApiResult;
import com.henu.exam.common.BusinessException;
import com.henu.exam.common.SessionUtils;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/teacher/exams/{examId}")
public class TeacherGradingController {

    private final GradingService gradingService;
    private final AuditService auditService;

    public TeacherGradingController(GradingService gradingService, AuditService auditService) {
        this.gradingService = gradingService;
        this.auditService = auditService;
    }

    private Long uid(HttpServletRequest http) {
        Long id = SessionUtils.userId(http);
        if (id == null) {
            throw new BusinessException(401, "未登录");
        }
        return id;
    }

    @PostMapping("/grade/auto")
    public ApiResult<Map<String, Object>> autoGrade(@PathVariable Long examId,
                                                    HttpServletRequest http) {
        Map<String, Object> data = gradingService.autoGrade(examId, uid(http), SessionUtils.isAdmin(http));
        auditService.log(http, uid(http), SessionUtils.role(http), "GRADE_AUTO",
                String.valueOf(examId), data.toString());
        return ApiResult.ok(data);
    }

    @GetMapping("/grade/pending")
    public ApiResult<List<Map<String, Object>>> pending(@PathVariable Long examId,
                                                        HttpServletRequest http) {
        return ApiResult.ok(gradingService.pending(examId, uid(http), SessionUtils.isAdmin(http)));
    }

    @PutMapping("/grade/{studentId}/{questionId}")
    public ApiResult<Void> gradeOne(@PathVariable Long examId, @PathVariable Long studentId,
                                    @PathVariable Long questionId,
                                    @RequestBody Map<String, String> body,
                                    HttpServletRequest http) {
        BigDecimal score = body.get("score") == null || body.get("score").isBlank()
                ? BigDecimal.ZERO : new BigDecimal(body.get("score"));
        gradingService.gradeOne(examId, studentId, questionId, score, body.get("comment"),
                uid(http), SessionUtils.isAdmin(http));
        auditService.log(http, uid(http), SessionUtils.role(http), "GRADE_MANUAL",
                String.valueOf(examId), "student=" + studentId + ", q=" + questionId + ", score=" + score);
        return ApiResult.ok();
    }

    @PutMapping("/scores/{studentId}")
    public ApiResult<Void> setTotal(@PathVariable Long examId, @PathVariable Long studentId,
                                    @RequestBody Map<String, String> body,
                                    HttpServletRequest http) {
        BigDecimal total = body.get("totalScore") == null || body.get("totalScore").isBlank()
                ? BigDecimal.ZERO : new BigDecimal(body.get("totalScore"));
        gradingService.setTotal(examId, studentId, total, body.get("comment"),
                uid(http), SessionUtils.isAdmin(http));
        auditService.log(http, uid(http), SessionUtils.role(http), "GRADE_TOTAL",
                String.valueOf(examId), "student=" + studentId + ", total=" + total);
        return ApiResult.ok();
    }
    @GetMapping("/scores")
    public ApiResult<Map<String, Object>> scores(@PathVariable Long examId,
                                                 HttpServletRequest http) {
        return ApiResult.ok(gradingService.scores(examId, uid(http), SessionUtils.isAdmin(http)));
    }

    @GetMapping("/scores/export.xlsx")
    public void exportScoresXlsx(@PathVariable Long examId, HttpServletRequest http,
                                 HttpServletResponse response) throws IOException {
        byte[] bytes = gradingService.exportScoresXlsx(examId, uid(http), SessionUtils.isAdmin(http));
        auditService.log(http, uid(http), SessionUtils.role(http), "GRADE_EXPORT_XLSX",
                String.valueOf(examId), null);
        String fileName = "\u6210\u7ee9\u5355_" + examId + ".xlsx";
        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        response.setHeader("Content-Disposition",
                "attachment; filename=\"" + fileName + "\"; filename*=UTF-8''"
                        + java.net.URLEncoder.encode(fileName, java.nio.charset.StandardCharsets.UTF_8));
        response.getOutputStream().write(bytes);
    }

    @GetMapping("/scores/export")
    public void exportScores(@PathVariable Long examId, HttpServletRequest http,
                             HttpServletResponse response) throws IOException {
        String csv = gradingService.exportScoresCsv(examId, uid(http), SessionUtils.isAdmin(http));
        auditService.log(http, uid(http), SessionUtils.role(http), "GRADE_EXPORT",
                String.valueOf(examId), null);
        String fileName = "成绩单_" + examId + ".csv";
        response.setContentType("text/csv;charset=UTF-8");
        response.setHeader("Content-Disposition",
                "attachment; filename=\"" + fileName + "\"; filename*=UTF-8''"
                        + java.net.URLEncoder.encode(fileName, java.nio.charset.StandardCharsets.UTF_8));
        response.getOutputStream().write(csv.getBytes(java.nio.charset.StandardCharsets.UTF_8));
    }

    @PostMapping("/publish")
    public ApiResult<Void> publish(@PathVariable Long examId, HttpServletRequest http) {
        gradingService.publish(examId, uid(http), SessionUtils.isAdmin(http));
        auditService.log(http, uid(http), SessionUtils.role(http), "GRADE_PUBLISH",
                String.valueOf(examId), null);
        return ApiResult.ok();
    }
}
