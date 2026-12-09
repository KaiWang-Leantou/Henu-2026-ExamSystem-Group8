package com.henu.exam.file;

import java.io.IOException;
import java.io.InputStream;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.henu.exam.admin.AdminConfigService;
import com.henu.exam.audit.AuditService;
import com.henu.exam.common.ApiResult;
import com.henu.exam.common.BusinessException;
import com.henu.exam.common.SessionUtils;
import com.henu.exam.entity.Exam;
import com.henu.exam.entity.ExamStudent;
import com.henu.exam.entity.FileAsset;
import com.henu.exam.exam.ExamService;
import com.henu.exam.exam.ExamStatus;
import com.henu.exam.mapper.ExamStudentMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/teacher/exams/{examId}")
public class TeacherFileController {

    private static final Logger log = LoggerFactory.getLogger(TeacherFileController.class);

    private static final List<String> PAPER_EXT = List.of(
            ".pdf", ".doc", ".docx", ".txt", ".zip", ".rar", ".7z", ".md");

    private final ExamService examService;
    private final FileStorageService storage;
    private final FileAssetService assetService;
    private final ExamStudentMapper examStudentMapper;
    private final AdminConfigService configService;
    private final AuditService auditService;

    public TeacherFileController(ExamService examService, FileStorageService storage,
                                 FileAssetService assetService, ExamStudentMapper examStudentMapper,
                                 AdminConfigService configService, AuditService auditService) {
        this.examService = examService;
        this.storage = storage;
        this.assetService = assetService;
        this.examStudentMapper = examStudentMapper;
        this.configService = configService;
        this.auditService = auditService;
    }

    private Long uid(HttpServletRequest http) {
        Long id = SessionUtils.userId(http);
        if (id == null) {
            throw new BusinessException(401, "未登录");
        }
        return id;
    }

    private long maxBytes(Exam exam) {
        long configured = Long.parseLong(configService.get("file.max.size", "2097152"));
        long examLimit = exam.getMaxFileSize() == null ? configured : exam.getMaxFileSize();
        return Math.min(configured, examLimit);
    }

    // ---------------- 试卷 ----------------

    @PostMapping(value = "/paper", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ApiResult<Map<String, Object>> uploadPaper(@PathVariable Long examId,
                                                      @RequestParam("file") MultipartFile file,
                                                      HttpServletRequest http) throws IOException {
        Exam exam = examService.getOwned(examId, uid(http), SessionUtils.isAdmin(http));
        if (!ExamStatus.of(exam.getStatus()).isEditable()) {
            throw new BusinessException(409, "考试已开始，不能再上传试卷");
        }
        if (file.isEmpty()) {
            throw new BusinessException(422, "文件为空");
        }
        String name = file.getOriginalFilename() == null ? "" : file.getOriginalFilename();
        String ext = FileStorageService.extensionOf(name).toLowerCase();
        if (!PAPER_EXT.contains(ext)) {
            throw new BusinessException(422, "不支持的试卷格式: " + ext + "，允许 " + String.join("/", PAPER_EXT));
        }
        long limit = maxBytes(exam);
        if (file.getSize() > limit) {
            throw new BusinessException(422, "文件超过上限 " + (limit / 1024) + " KB");
        }

        // 覆盖旧试卷
        for (FileAsset old : assetService.listByExamAndKind(examId, "PAPER")) {
            storage.deleteQuietly(old.getStoredPath());
            assetService.delete(old.getId());
        }

        FileStorageService.StoredFile stored;
        try (InputStream in = file.getInputStream()) {
            stored = storage.store(examId, null, name, in, limit);
        }

        FileAsset asset = new FileAsset();
        asset.setExamId(examId);
        asset.setKind("PAPER");
        asset.setOrigName(stored.origName);
        asset.setStoredPath(stored.relativePath);
        asset.setSizeBytes(stored.size);
        asset.setSha256(stored.sha256);
        assetService.save(asset);

        auditService.log(http, uid(http), SessionUtils.role(http), "PAPER_UPLOAD",
                String.valueOf(examId), stored.origName + " (" + stored.size + "B)");

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("id", asset.getId());
        data.put("name", stored.origName);
        data.put("size", stored.size);
        return ApiResult.ok(data);
    }

    @GetMapping("/paper")
    public void downloadPaper(@PathVariable Long examId, HttpServletRequest http,
                              HttpServletResponse response) throws IOException {
        examService.getOwned(examId, uid(http), SessionUtils.isAdmin(http));
        FileAsset asset = assetService.latestPaper(examId);
        if (asset == null) {
            throw new BusinessException(404, "尚未上传试卷");
        }
        Path path = storage.resolve(asset.getStoredPath());
        if (!Files.exists(path)) {
            throw new BusinessException(404, "试卷文件已丢失");
        }
        writeAttachment(response, asset.getOrigName(), path);
    }

    @DeleteMapping("/paper")
    public ApiResult<Void> deletePaper(@PathVariable Long examId, HttpServletRequest http) {
        Exam exam = examService.getOwned(examId, uid(http), SessionUtils.isAdmin(http));
        if (!ExamStatus.of(exam.getStatus()).isEditable()) {
            throw new BusinessException(409, "考试已开始，不能删除试卷");
        }
        for (FileAsset old : assetService.listByExamAndKind(examId, "PAPER")) {
            storage.deleteQuietly(old.getStoredPath());
            assetService.delete(old.getId());
        }
        auditService.log(http, uid(http), SessionUtils.role(http), "PAPER_DELETE",
                String.valueOf(examId), null);
        return ApiResult.ok();
    }

    // ---------------- 文件清单与打包 ----------------

    @GetMapping("/files")
    public ApiResult<Map<String, Object>> listFiles(@PathVariable Long examId, HttpServletRequest http) {
        examService.getOwned(examId, uid(http), SessionUtils.isAdmin(http));
        List<FileAsset> assets = assetService.listByExam(examId);
        Map<Long, ExamStudent> students = new LinkedHashMap<>();
        for (ExamStudent s : examStudentMapper.selectList(new LambdaQueryWrapper<ExamStudent>()
                .eq(ExamStudent::getExamId, examId))) {
            students.put(s.getId(), s);
        }

        List<Map<String, Object>> items = new ArrayList<>();
        for (FileAsset a : assets) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", a.getId());
            item.put("kind", a.getKind());
            item.put("name", a.getOrigName());
            item.put("size", a.getSizeBytes());
            item.put("uploadedAt", a.getUploadedAt());
            ExamStudent stu = a.getStudentId() == null ? null : students.get(a.getStudentId());
            item.put("sno", stu == null ? null : stu.getSno());
            item.put("sname", stu == null ? null : stu.getSname());
            items.add(item);
        }
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("total", items.size());
        data.put("items", items);
        return ApiResult.ok(data);
    }

    @GetMapping("/files/{assetId}")
    public void downloadOne(@PathVariable Long examId, @PathVariable Long assetId,
                            HttpServletRequest http, HttpServletResponse response) throws IOException {
        examService.getOwned(examId, uid(http), SessionUtils.isAdmin(http));
        FileAsset asset = assetService.listByExam(examId).stream()
                .filter(a -> a.getId().equals(assetId))
                .findFirst()
                .orElseThrow(() -> new BusinessException(404, "文件不存在"));
        Path path = storage.resolve(asset.getStoredPath());
        if (!Files.exists(path)) {
            throw new BusinessException(404, "文件已丢失");
        }
        writeAttachment(response, asset.getOrigName(), path);
    }

    /**
     * 打包下载：试卷 + 所有学生答案，流式写出，避免大文件占内存。
     */
    @GetMapping("/files/zip")
    public void downloadZip(@PathVariable Long examId, HttpServletRequest http,
                            HttpServletResponse response) throws IOException {
        Exam exam = examService.getOwned(examId, uid(http), SessionUtils.isAdmin(http));
        List<FileAsset> assets = assetService.listByExam(examId);
        if (assets.isEmpty()) {
            throw new BusinessException(404, "暂无文件可打包");
        }
        Map<Long, ExamStudent> students = new LinkedHashMap<>();
        for (ExamStudent s : examStudentMapper.selectList(new LambdaQueryWrapper<ExamStudent>()
                .eq(ExamStudent::getExamId, examId))) {
            students.put(s.getId(), s);
        }

        String zipName = exam.getTitle() + "_答卷.zip";
        response.setContentType("application/zip");
        response.setHeader("Content-Disposition", contentDisposition(zipName));

        java.util.Set<String> usedNames = new java.util.HashSet<>();
        try (ZipOutputStream zos = new ZipOutputStream(response.getOutputStream())) {
            for (FileAsset a : assets) {
                Path path = storage.resolve(a.getStoredPath());
                if (!Files.exists(path)) {
                    continue;
                }
                String entry;
                if (a.getStudentId() == null) {
                    entry = "试卷/" + a.getOrigName();
                } else {
                    ExamStudent stu = students.get(a.getStudentId());
                    String prefix;
                    if (stu == null) {
                        prefix = "答卷/未知学生_" + a.getStudentId();
                    } else {
                        String klass = stu.getSclass() == null || stu.getSclass().isBlank()
                                ? "未分班" : safeName(stu.getSclass().trim());
                        prefix = "答卷/" + klass + "/"
                                + safeName(stu.getSno()) + "_" + safeName(stu.getSname());
                    }
                    entry = prefix + "/" + a.getOrigName();
                }
                zos.putNextEntry(new ZipEntry(uniqueEntry(usedNames, entry)));
                Files.copy(path, zos);
                zos.closeEntry();
            }
            zos.finish();
        } catch (IOException e) {
            log.warn("打包下载失败: {}", e.getMessage());
        }
        auditService.log(http, uid(http), SessionUtils.role(http), "FILES_ZIP",
                String.valueOf(examId), zipName);
    }

    /** 目录/文件名安全化：去掉路径分隔符与 Windows 非法字符 */
    private String safeName(String raw) {
        if (raw == null || raw.isBlank()) {
            return "未命名";
        }
        return raw.replaceAll("[\\\\/:*?\"<>|\\r\\n\\t]", "_").trim();
    }

    /** 同名条目加序号，避免 ZipException: duplicate entry */
    private String uniqueEntry(java.util.Set<String> used, String entry) {
        if (used.add(entry)) {
            return entry;
        }
        int dot = entry.lastIndexOf('.');
        String base = dot < 0 ? entry : entry.substring(0, dot);
        String ext = dot < 0 ? "" : entry.substring(dot);
        for (int i = 2; ; i++) {
            String candidate = base + "(" + i + ")" + ext;
            if (used.add(candidate)) {
                return candidate;
            }
        }
    }

    private void writeAttachment(HttpServletResponse response, String name, Path path)
            throws IOException {
        response.setContentType(MediaType.APPLICATION_OCTET_STREAM_VALUE);
        response.setHeader("Content-Disposition", contentDisposition(name));
        response.setContentLengthLong(Files.size(path));
        Files.copy(path, response.getOutputStream());
    }

    private static String contentDisposition(String name) {
        String encoded = URLEncoder.encode(name, StandardCharsets.UTF_8).replace("+", "%20");
        return "attachment; filename=\"download\"; filename*=UTF-8''" + encoded;
    }
}
