package com.henu.exam.student;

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

import com.henu.exam.audit.AuditService;
import com.henu.exam.common.ApiResult;
import com.henu.exam.common.BusinessException;
import com.henu.exam.common.SessionUtils;
import com.henu.exam.entity.FileAsset;
import com.henu.exam.file.FileStorageService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/student")
public class StudentController {

    private final StudentExamService studentExamService;
    private final FileStorageService storage;
    private final AuditService auditService;

    public StudentController(StudentExamService studentExamService, FileStorageService storage,
                             AuditService auditService) {
        this.studentExamService = studentExamService;
        this.storage = storage;
        this.auditService = auditService;
    }

    @GetMapping("/exam")
    public ApiResult<Map<String, Object>> exam(HttpServletRequest http) {
        return ApiResult.ok(studentExamService.current(http));
    }

    @GetMapping("/result")
    public ApiResult<Map<String, Object>> result(HttpServletRequest http) {
        return ApiResult.ok(studentExamService.result(http));
    }
    @GetMapping("/paper")
    public void downloadPaper(HttpServletRequest http, HttpServletResponse response) throws IOException {
        FileAsset asset = studentExamService.paper(http);
        Path path = storage.resolve(asset.getStoredPath());
        if (!Files.exists(path)) {
            throw new BusinessException(404, "试卷文件已丢失");
        }
        response.setContentType(MediaType.APPLICATION_OCTET_STREAM_VALUE);
        response.setHeader("Content-Disposition", contentDisposition(asset.getOrigName()));
        response.setContentLengthLong(Files.size(path));
        Files.copy(path, response.getOutputStream());
        auditService.log(http, SessionUtils.userId(http), SessionUtils.role(http),
                "PAPER_DOWNLOAD", String.valueOf(asset.getExamId()), asset.getOrigName());
    }

    @PostMapping("/upload")
    public ApiResult<Map<String, Object>> upload(@RequestParam("file") MultipartFile file,
                                                 HttpServletRequest http) throws IOException {
        if (file.isEmpty()) {
            throw new BusinessException(422, "文件为空");
        }
        String name = file.getOriginalFilename() == null ? "answer" : file.getOriginalFilename();
        FileAsset asset;
        try (InputStream in = file.getInputStream()) {
            asset = studentExamService.upload(http, name, in, file.getSize());
        }
        auditService.log(http, SessionUtils.userId(http), SessionUtils.role(http),
                "ANSWER_UPLOAD", String.valueOf(asset.getExamId()),
                asset.getOrigName() + " (" + asset.getSizeBytes() + "B)");

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("id", asset.getId());
        data.put("name", asset.getOrigName());
        data.put("size", asset.getSizeBytes());
        data.put("uploadedAt", asset.getUploadedAt());
        return ApiResult.ok(data);
    }

    @GetMapping("/files")
    public ApiResult<Map<String, Object>> files(HttpServletRequest http) {
        List<FileAsset> assets = studentExamService.myFiles(http);
        List<Map<String, Object>> items = new ArrayList<>();
        for (FileAsset a : assets) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", a.getId());
            item.put("name", a.getOrigName());
            item.put("size", a.getSizeBytes());
            item.put("uploadedAt", a.getUploadedAt());
            items.add(item);
        }
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("total", items.size());
        data.put("items", items);
        return ApiResult.ok(data);
    }

    @GetMapping("/files/{id}")
    public void downloadOwn(@PathVariable Long id, HttpServletRequest http,
                            HttpServletResponse response) throws IOException {
        FileAsset asset = studentExamService.ownFile(http, id);
        Path path = storage.resolve(asset.getStoredPath());
        if (!Files.exists(path)) {
            throw new BusinessException(404, "文件已丢失");
        }
        response.setContentType(MediaType.APPLICATION_OCTET_STREAM_VALUE);
        response.setHeader("Content-Disposition", contentDisposition(asset.getOrigName()));
        response.setContentLengthLong(Files.size(path));
        Files.copy(path, response.getOutputStream());
    }

    private static String contentDisposition(String name) {
        String encoded = URLEncoder.encode(name, StandardCharsets.UTF_8).replace("+", "%20");
        return "attachment; filename=\"download\"; filename*=UTF-8''" + encoded;
    }
}
