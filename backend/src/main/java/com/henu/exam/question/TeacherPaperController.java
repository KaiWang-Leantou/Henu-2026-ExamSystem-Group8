package com.henu.exam.question;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.henu.exam.audit.AuditService;
import com.henu.exam.common.ApiResult;
import com.henu.exam.common.BusinessException;
import com.henu.exam.common.SessionUtils;
import com.henu.exam.question.dto.PaperAddRequest;
import com.henu.exam.question.dto.PaperItemVO;
import com.henu.exam.question.dto.QuestionSaveRequest;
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
@RequestMapping("/api/teacher/exams/{examId}/questions")
public class TeacherPaperController {

    private final PaperService paperService;
    private final AuditService auditService;

    public TeacherPaperController(PaperService paperService, AuditService auditService) {
        this.paperService = paperService;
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
    public ApiResult<Map<String, Object>> list(@PathVariable Long examId, HttpServletRequest http) {
        Long uid = uid(http);
        boolean admin = SessionUtils.isAdmin(http);
        List<PaperItemVO> items = paperService.list(examId, uid, admin);
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("count", items.size());
        data.put("totalScore", paperService.totalScore(examId));
        data.put("items", items);
        return ApiResult.ok(data);
    }

    @PostMapping("/from-bank")
    public ApiResult<Void> addFromBank(@PathVariable Long examId,
                                       @Valid @RequestBody PaperAddRequest request,
                                       HttpServletRequest http) {
        paperService.addFromBank(examId, uid(http), SessionUtils.isAdmin(http), request.getQuestionId());
        return ApiResult.ok();
    }

    @PostMapping("/new")
    public ApiResult<Map<String, Object>> createAndAdd(@PathVariable Long examId,
                                                       @Valid @RequestBody QuestionSaveRequest request,
                                                       HttpServletRequest http) {
        Long itemId = paperService.createAndAdd(examId, uid(http), SessionUtils.isAdmin(http), request);
        auditService.log(http, uid(http), SessionUtils.role(http),
                "PAPER_ADD", String.valueOf(examId), request.getQtype());
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("itemId", itemId);
        return ApiResult.ok(data);
    }

    @PutMapping("/items/{itemId}")
    public ApiResult<Void> updateItem(@PathVariable Long examId, @PathVariable Long itemId,
                                      @RequestParam(required = false) BigDecimal score,
                                      @RequestParam(required = false) Integer sortOrder,
                                      HttpServletRequest http) {
        paperService.updateItem(examId, itemId, uid(http), SessionUtils.isAdmin(http), score, sortOrder);
        return ApiResult.ok();
    }

    @DeleteMapping("/items/{itemId}")
    public ApiResult<Void> removeItem(@PathVariable Long examId, @PathVariable Long itemId,
                                      HttpServletRequest http) {
        paperService.removeItem(examId, itemId, uid(http), SessionUtils.isAdmin(http));
        return ApiResult.ok();
    }

    @PostMapping("/items/{itemId}/move")
    public ApiResult<Void> move(@PathVariable Long examId, @PathVariable Long itemId,
                                @RequestParam String direction, HttpServletRequest http) {
        paperService.move(examId, itemId, uid(http), SessionUtils.isAdmin(http), direction);
        return ApiResult.ok();
    }
}
