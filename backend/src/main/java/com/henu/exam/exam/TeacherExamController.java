package com.henu.exam.exam;

import com.henu.exam.audit.AuditService;
import com.henu.exam.common.ApiResult;
import com.henu.exam.common.BusinessException;
import com.henu.exam.common.PageResult;
import com.henu.exam.common.SessionUtils;
import com.henu.exam.entity.Exam;
import com.henu.exam.exam.dto.ExamCreateRequest;
import com.henu.exam.exam.dto.ExamStudentVO;
import com.henu.exam.exam.dto.ExamUpdateRequest;
import com.henu.exam.exam.dto.ExamVO;
import com.henu.exam.exam.dto.ImportResult;
import com.henu.exam.exam.dto.StudentAddRequest;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/teacher/exams")
public class TeacherExamController {

    private final ExamService examService;
    private final ExamStudentService studentService;
    private final AuditService auditService;

    public TeacherExamController(ExamService examService, ExamStudentService studentService,
                                 AuditService auditService) {
        this.examService = examService;
        this.studentService = studentService;
        this.auditService = auditService;
    }

    private Long uid(HttpServletRequest http) {
        Long id = SessionUtils.userId(http);
        if (id == null) {
            throw new BusinessException(401, "未登录");
        }
        return id;
    }

    private boolean isAdmin(HttpServletRequest http) {
        return SessionUtils.isAdmin(http);
    }

    @GetMapping
    public ApiResult<PageResult<ExamVO>> page(@RequestParam(defaultValue = "1") int page,
                                              @RequestParam(defaultValue = "20") int size,
                                              @RequestParam(required = false) String status,
                                              @RequestParam(required = false) String keyword,
                                              HttpServletRequest http) {
        return ApiResult.ok(examService.page(uid(http), isAdmin(http), page, size, status, keyword));
    }

    @PostMapping
    public ApiResult<ExamVO> create(@Valid @RequestBody ExamCreateRequest request,
                                    HttpServletRequest http) {
        ExamVO vo = examService.create(uid(http), request);
        auditService.log(http, uid(http), SessionUtils.role(http),
                "EXAM_CREATE", String.valueOf(vo.getId()), vo.getTitle());
        return ApiResult.ok(vo);
    }

    @GetMapping("/{id}")
    public ApiResult<ExamVO> get(@PathVariable Long id, HttpServletRequest http) {
        Exam exam = examService.getOwned(id, uid(http), isAdmin(http));
        ExamVO vo = ExamVO.from(exam);
        vo.setStudentCount(Math.toIntExact(studentService
                .page(id, uid(http), isAdmin(http), 1, 1, null).getTotal()));
        return ApiResult.ok(vo);
    }

    @PutMapping("/{id}")
    public ApiResult<Void> update(@PathVariable Long id,
                                  @Valid @RequestBody ExamUpdateRequest request,
                                  HttpServletRequest http) {
        examService.update(id, uid(http), isAdmin(http), request);
        auditService.log(http, uid(http), SessionUtils.role(http),
                "EXAM_UPDATE", String.valueOf(id), request.getTitle());
        return ApiResult.ok();
    }

    @DeleteMapping("/{id}")
    public ApiResult<Void> delete(@PathVariable Long id, HttpServletRequest http) {
        examService.delete(id, uid(http), isAdmin(http));
        auditService.log(http, uid(http), SessionUtils.role(http),
                "EXAM_DELETE", String.valueOf(id), null);
        return ApiResult.ok();
    }

    @PostMapping("/{id}/ready")
    public ApiResult<Void> ready(@PathVariable Long id, HttpServletRequest http) {
        examService.ready(id, uid(http), isAdmin(http));
        auditService.log(http, uid(http), SessionUtils.role(http),
                "EXAM_READY", String.valueOf(id), null);
        return ApiResult.ok();
    }

    @PostMapping("/{id}/start")
    public ApiResult<Void> start(@PathVariable Long id, HttpServletRequest http) {
        examService.start(id, uid(http), isAdmin(http));
        auditService.log(http, uid(http), SessionUtils.role(http),
                "EXAM_START", String.valueOf(id), null);
        return ApiResult.ok();
    }

    @PostMapping("/{id}/finish")
    public ApiResult<Void> finish(@PathVariable Long id, HttpServletRequest http) {
        examService.finish(id, uid(http), isAdmin(http));
        auditService.log(http, uid(http), SessionUtils.role(http),
                "EXAM_FINISH", String.valueOf(id), null);
        return ApiResult.ok();
    }

    @PostMapping("/{id}/draft")
    public ApiResult<Void> backToDraft(@PathVariable Long id, HttpServletRequest http) {
        examService.backToDraft(id, uid(http), isAdmin(http));
        auditService.log(http, uid(http), SessionUtils.role(http),
                "EXAM_DRAFT", String.valueOf(id), null);
        return ApiResult.ok();
    }

    @PostMapping("/{id}/archive")
    public ApiResult<Void> archive(@PathVariable Long id, HttpServletRequest http) {
        examService.archive(id, uid(http), isAdmin(http));
        auditService.log(http, uid(http), SessionUtils.role(http),
                "EXAM_ARCHIVE", String.valueOf(id), null);
        return ApiResult.ok();
    }
    // ---------- 名单 ----------

    @GetMapping("/{id}/students")
    public ApiResult<PageResult<ExamStudentVO>> students(@PathVariable Long id,
                                                         @RequestParam(defaultValue = "1") int page,
                                                         @RequestParam(defaultValue = "20") int size,
                                                         @RequestParam(required = false) String keyword,
                                                         HttpServletRequest http) {
        return ApiResult.ok(studentService.page(id, uid(http), isAdmin(http), page, size, keyword));
    }

    @PostMapping("/{id}/students")
    public ApiResult<Void> addStudent(@PathVariable Long id,
                                      @Valid @RequestBody StudentAddRequest request,
                                      HttpServletRequest http) {
        studentService.add(id, uid(http), isAdmin(http), request);
        return ApiResult.ok();
    }

    @PutMapping("/{id}/students/{sid}")
    public ApiResult<Void> updateStudent(@PathVariable Long id, @PathVariable Long sid,
                                         @Valid @RequestBody StudentAddRequest request,
                                         HttpServletRequest http) {
        studentService.update(id, sid, uid(http), isAdmin(http), request);
        return ApiResult.ok();
    }

    @DeleteMapping("/{id}/students/{sid}")
    public ApiResult<Void> deleteStudent(@PathVariable Long id, @PathVariable Long sid,
                                         HttpServletRequest http) {
        studentService.delete(id, sid, uid(http), isAdmin(http));
        return ApiResult.ok();
    }

    @PostMapping(value = "/{id}/students/import", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ApiResult<ImportResult> importStudents(@PathVariable Long id,
                                                  @RequestParam("file") MultipartFile file,
                                                  HttpServletRequest http) {
        String name = file.getOriginalFilename() == null ? "" : file.getOriginalFilename().toLowerCase();
        try {
            ImportResult result;
            if (name.endsWith(".xlsx") || name.endsWith(".xls")) {
                result = studentService.importRows(id, uid(http), isAdmin(http),
                        com.henu.exam.excel.XlsxStudentParser.parse(file.getInputStream()));
            } else {
                result = studentService.importCsv(
                        id, uid(http), isAdmin(http), file.getBytes());
            }
            auditService.log(http, uid(http), SessionUtils.role(http),
                    "STUDENT_IMPORT", String.valueOf(id),
                    "导入 " + result.getInserted() + " 条，跳过 " + result.getSkipped() + " 条");
            return ApiResult.ok(result);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            throw new BusinessException(422, "文件解析失败：" + e.getMessage());
        }
    }
}
