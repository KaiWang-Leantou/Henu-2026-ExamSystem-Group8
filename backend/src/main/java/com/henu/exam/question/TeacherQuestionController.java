package com.henu.exam.question;

import com.henu.exam.audit.AuditService;
import com.henu.exam.common.ApiResult;
import com.henu.exam.common.BusinessException;
import com.henu.exam.common.PageResult;
import com.henu.exam.common.SessionUtils;
import com.henu.exam.question.dto.QuestionSaveRequest;
import com.henu.exam.question.dto.QuestionVO;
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
@RequestMapping("/api/teacher/questions")
public class TeacherQuestionController {

    private final QuestionService questionService;
    private final AuditService auditService;

    public TeacherQuestionController(QuestionService questionService, AuditService auditService) {
        this.questionService = questionService;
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
    public ApiResult<PageResult<QuestionVO>> page(@RequestParam(defaultValue = "1") int page,
                                                  @RequestParam(defaultValue = "20") int size,
                                                  @RequestParam(required = false) String qtype,
                                                  @RequestParam(required = false) String keyword,
                                                  HttpServletRequest http) {
        return ApiResult.ok(questionService.page(uid(http), page, size, qtype, keyword, true));
    }

    @GetMapping("/{id}")
    public ApiResult<QuestionVO> get(@PathVariable Long id, HttpServletRequest http) {
        return ApiResult.ok(questionService.get(id, uid(http)));
    }

    @PostMapping
    public ApiResult<QuestionVO> create(@Valid @RequestBody QuestionSaveRequest request,
                                        HttpServletRequest http) {
        QuestionVO vo = questionService.create(uid(http), request, null);
        auditService.log(http, uid(http), SessionUtils.role(http),
                "QUESTION_CREATE", String.valueOf(vo.getId()), request.getQtype());
        return ApiResult.ok(vo);
    }

    @PutMapping("/{id}")
    public ApiResult<QuestionVO> update(@PathVariable Long id,
                                        @Valid @RequestBody QuestionSaveRequest request,
                                        HttpServletRequest http) {
        QuestionVO vo = questionService.update(id, uid(http), request);
        auditService.log(http, uid(http), SessionUtils.role(http),
                "QUESTION_UPDATE", String.valueOf(id), request.getQtype());
        return ApiResult.ok(vo);
    }

    @DeleteMapping("/{id}")
    public ApiResult<Void> delete(@PathVariable Long id, HttpServletRequest http) {
        questionService.delete(id, uid(http));
        auditService.log(http, uid(http), SessionUtils.role(http),
                "QUESTION_DELETE", String.valueOf(id), null);
        return ApiResult.ok();
    }
}
