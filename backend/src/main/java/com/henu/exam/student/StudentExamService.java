package com.henu.exam.student;

import java.io.InputStream;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.henu.exam.admin.AdminConfigService;
import com.henu.exam.common.BusinessException;
import com.henu.exam.common.IpUtils;
import com.henu.exam.common.SessionKeys;
import com.henu.exam.entity.Exam;
import com.henu.exam.entity.ExamStudent;
import com.henu.exam.entity.FileAsset;
import com.henu.exam.exam.ExamStatus;
import com.henu.exam.file.FileAssetService;
import com.henu.exam.file.FileStorageService;
import com.henu.exam.mapper.ExamMapper;
import com.henu.exam.mapper.ExamStudentMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class StudentExamService {

    private static final List<String> ANSWER_EXT = List.of(
            ".doc", ".docx", ".pdf", ".txt", ".zip", ".rar", ".7z",
            ".jpg", ".jpeg", ".png", ".gif", ".md", ".c", ".cpp", ".java", ".py", ".sql");

    private final ExamMapper examMapper;
    private final ExamStudentMapper examStudentMapper;
    private final FileAssetService fileAssetService;
    private final FileStorageService storage;
    private final AdminConfigService configService;
    private final com.henu.exam.mapper.ExamQuestionMapper examQuestionMapper;
    private final com.henu.exam.notify.NoticeSender noticeSender;

    public StudentExamService(ExamMapper examMapper, ExamStudentMapper examStudentMapper,
                              FileAssetService fileAssetService, FileStorageService storage,
                              AdminConfigService configService,
                              com.henu.exam.mapper.ExamQuestionMapper examQuestionMapper,
                              com.henu.exam.notify.NoticeSender noticeSender) {
        this.examMapper = examMapper;
        this.examStudentMapper = examStudentMapper;
        this.fileAssetService = fileAssetService;
        this.storage = storage;
        this.configService = configService;
        this.examQuestionMapper = examQuestionMapper;
        this.noticeSender = noticeSender;
    }

    /** 校验会话 + 考试进行中 + IP 未变。 */
    public Exam requireRunningExam(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session == null || session.getAttribute(SessionKeys.EXAM_ID) == null) {
            throw new BusinessException(401, "未登录或会话已过期");
        }
        Long examId = (Long) session.getAttribute(SessionKeys.EXAM_ID);
        Exam exam = examMapper.selectById(examId);
        if (exam == null || !ExamStatus.RUNNING.name().equals(exam.getStatus())) {
            throw new BusinessException(409, "考试已结束或未开始");
        }
        if (LocalDateTime.now().isAfter(exam.getStartTime().plusMinutes(exam.getDurationMin()))) {
            throw new BusinessException(409, "考试时间已到，禁止继续操作");
        }
        String boundIp = (String) session.getAttribute(SessionKeys.BOUND_IP);
        String currentIp = IpUtils.getClientIp(request);
        if (configService.ipBindingEnabled() && boundIp != null
                && !"record-only".equalsIgnoreCase(configService.ipBindingMode())
                && !boundIp.equals(currentIp)) {
            throw new BusinessException(403, "IP 已变更（原 " + boundIp + "），请联系监考教师解锁");
        }
        return exam;
    }

    public Map<String, Object> current(HttpServletRequest request) {
        Exam exam = requireRunningExam(request);
        HttpSession session = request.getSession(false);
        Long studentId = (Long) session.getAttribute(SessionKeys.USER_ID);
        ExamStudent student = examStudentMapper.selectById(studentId);

        LocalDateTime endTime = exam.getStartTime().plusMinutes(exam.getDurationMin());
        long remain = Math.max(0, Duration.between(LocalDateTime.now(), endTime).getSeconds());

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("examId", exam.getId());
        data.put("title", exam.getTitle());
        data.put("mode", exam.getMode());
        data.put("startTime", exam.getStartTime());
        data.put("endTime", endTime);
        data.put("remainSeconds", remain);
        data.put("sno", student == null ? null : student.getSno());
        data.put("sname", student == null ? null : student.getSname());
        data.put("sclass", student == null ? null : student.getSclass());
        data.put("seatNo", student == null ? null : student.getSeatNo());
        data.put("status", student == null ? null : student.getStatus());
        data.put("paperUploaded", fileAssetService.latestPaper(exam.getId()) != null);
        return data;
    }

    /** 学生查自己的成绩（教师发布后可见）。 */
    public Map<String, Object> result(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session == null || session.getAttribute(SessionKeys.EXAM_ID) == null) {
            throw new BusinessException(401, "未登录或会话已过期");
        }
        Long examId = (Long) session.getAttribute(SessionKeys.EXAM_ID);
        Long studentId = (Long) session.getAttribute(SessionKeys.USER_ID);
        Exam exam = examMapper.selectById(examId);
        if (exam == null) {
            throw new BusinessException(404, "考试不存在");
        }
        if (!ExamStatus.DONE.name().equals(exam.getStatus())) {
            throw new BusinessException(409, "成绩尚未发布");
        }
        ExamStudent student = examStudentMapper.selectById(studentId);
        BigDecimal fullScore = BigDecimal.ZERO;
        for (com.henu.exam.entity.ExamQuestion item : examQuestionMapper.selectList(
                new LambdaQueryWrapper<com.henu.exam.entity.ExamQuestion>()
                        .eq(com.henu.exam.entity.ExamQuestion::getExamId, examId))) {
            fullScore = fullScore.add(item.getScore() == null ? BigDecimal.ZERO : item.getScore());
        }
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("examId", examId);
        data.put("title", exam.getTitle());
        data.put("sno", student == null ? null : student.getSno());
        data.put("sname", student == null ? null : student.getSname());
        data.put("totalScore", student == null ? null : student.getTotalScore());
        data.put("fullScore", fullScore);
        data.put("submittedAt", student == null ? null : student.getSubmittedAt());
        data.put("published", true);
        return data;
    }
    public FileAsset paper(HttpServletRequest request) {
        Exam exam = requireRunningExam(request);
        FileAsset asset = fileAssetService.latestPaper(exam.getId());
        if (asset == null) {
            throw new BusinessException(404, "教师尚未上传试卷");
        }
        return asset;
    }

    public List<FileAsset> myFiles(HttpServletRequest request) {
        Exam exam = requireRunningExam(request);
        Long studentId = (Long) request.getSession(false).getAttribute(SessionKeys.USER_ID);
        return fileAssetService.listStudentAnswer(exam.getId(), studentId);
    }

    @Transactional
    public FileAsset upload(HttpServletRequest request, String origName, InputStream in, long size) {
        Exam exam = requireRunningExam(request);
        if (Integer.valueOf(0).equals(exam.getAllowUpload())) {
            throw new BusinessException(403, "本场考试不允许上传附件");
        }
        Long studentId = (Long) request.getSession(false).getAttribute(SessionKeys.USER_ID);
        String ext = FileStorageService.extensionOf(origName).toLowerCase();
        if (!ANSWER_EXT.contains(ext)) {
            throw new BusinessException(422, "不支持的文件类型: " + ext);
        }
        long configured = Long.parseLong(configService.get("file.max.size", "2097152"));
        long examLimit = exam.getMaxFileSize() == null ? configured : exam.getMaxFileSize();
        long limit = Math.min(configured, examLimit);
        if (size > limit) {
            throw new BusinessException(422, "文件超过上限 " + (limit / 1024) + " KB");
        }

        FileStorageService.StoredFile stored = storage.store(exam.getId(), studentId, origName, in, limit);
        FileAsset asset = new FileAsset();
        asset.setExamId(exam.getId());
        asset.setStudentId(studentId);
        asset.setKind("ANSWER");
        asset.setOrigName(stored.origName);
        asset.setStoredPath(stored.relativePath);
        asset.setSizeBytes(stored.size);
        asset.setSha256(stored.sha256);
        fileAssetService.save(asset);

        ExamStudent patch = new ExamStudent();
        patch.setId(studentId);
        patch.setStatus("SUBMITTED");
        patch.setSubmittedAt(LocalDateTime.now());
        examStudentMapper.updateById(patch);
        ExamStudent student = examStudentMapper.selectById(studentId);
        if (student != null) {
            noticeSender.answerSubmitted(exam.getId(), student.getSno(), student.getSname());
        }
        return asset;
    }

    public FileAsset ownFile(HttpServletRequest request, Long assetId) {
        Exam exam = requireRunningExam(request);
        Long studentId = (Long) request.getSession(false).getAttribute(SessionKeys.USER_ID);
        FileAsset asset = fileAssetService.listStudentAnswer(exam.getId(), studentId).stream()
                .filter(a -> a.getId().equals(assetId))
                .findFirst()
                .orElseThrow(() -> new BusinessException(404, "文件不存在"));
        return asset;
    }
}
