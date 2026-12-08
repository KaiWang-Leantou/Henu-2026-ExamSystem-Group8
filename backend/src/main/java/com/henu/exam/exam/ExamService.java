package com.henu.exam.exam;

import java.time.Duration;
import java.time.LocalDateTime;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.henu.exam.admin.AdminConfigService;
import com.henu.exam.common.BusinessException;
import com.henu.exam.common.PageResult;
import com.henu.exam.entity.Exam;
import com.henu.exam.entity.ExamStudent;
import com.henu.exam.exam.dto.ExamCreateRequest;
import com.henu.exam.exam.dto.ExamUpdateRequest;
import com.henu.exam.exam.dto.ExamVO;
import com.henu.exam.mapper.ExamMapper;
import com.henu.exam.mapper.ExamStudentMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ExamService {

    private static final Logger log = LoggerFactory.getLogger(ExamService.class);

    private final ExamMapper examMapper;
    private final ExamStudentMapper examStudentMapper;
    private final AdminConfigService configService;

    public ExamService(ExamMapper examMapper, ExamStudentMapper examStudentMapper,
                       AdminConfigService configService) {
        this.examMapper = examMapper;
        this.examStudentMapper = examStudentMapper;
        this.configService = configService;
    }

    public PageResult<ExamVO> page(Long teacherId, boolean admin, int page, int size,
                                   String status, String keyword) {
        LambdaQueryWrapper<Exam> wrapper = new LambdaQueryWrapper<Exam>()
                .orderByDesc(Exam::getId);
        if (!admin) {
            wrapper.eq(Exam::getTeacherId, teacherId);
        }
        if (status != null && !status.isBlank()) {
            wrapper.eq(Exam::getStatus, status.trim());
        }
        if (keyword != null && !keyword.isBlank()) {
            wrapper.like(Exam::getTitle, keyword.trim());
        }
        Page<Exam> result = examMapper.selectPage(new Page<>(Math.max(page, 1),
                Math.min(Math.max(size, 1), 100)), wrapper);
        return PageResult.of(result.getTotal(), result.getRecords().stream().map(e -> {
            ExamVO vo = ExamVO.from(e);
            vo.setStudentCount(Math.toIntExact(examStudentMapper.selectCount(
                    new LambdaQueryWrapper<ExamStudent>().eq(ExamStudent::getExamId, e.getId()))));
            return vo;
        }).toList());
    }

    public Exam getOwned(Long id, Long teacherId, boolean admin) {
        Exam exam = examMapper.selectById(id);
        if (exam == null) {
            throw new BusinessException(404, "考试不存在");
        }
        if (!admin && !exam.getTeacherId().equals(teacherId)) {
            throw new BusinessException(403, "无权操作该考试");
        }
        return exam;
    }

    @Transactional
    public ExamVO create(Long teacherId, ExamCreateRequest request) {
        ExamMode mode = ExamMode.of(request.getMode());
        if (mode == null) {
            throw new BusinessException(422, "未知的考试模式: " + request.getMode());
        }
        ensureNoRunning(mode);

        Exam exam = new Exam();
        exam.setTeacherId(teacherId);
        exam.setTitle(request.getTitle().trim());
        exam.setMode(mode.name());
        exam.setStatus(ExamStatus.DRAFT.name());
        exam.setStartTime(request.getStartTime());
        exam.setDurationMin(request.getDurationMin());
        exam.setAutoStart(Boolean.TRUE.equals(request.getAutoStart()) ? 1 : 0);
        exam.setExamPass(request.getExamPass());
        exam.setAllowUpload(1);
        exam.setMaxFileSize(2097152);
        exam.setVersion(0);
        exam.setCreatedAt(LocalDateTime.now());
        examMapper.insert(exam);
        return ExamVO.from(exam);
    }

    @Transactional
    public void update(Long id, Long teacherId, boolean admin, ExamUpdateRequest request) {
        Exam exam = getOwned(id, teacherId, admin);
        if (!ExamStatus.of(exam.getStatus()).isEditable()) {
            throw new BusinessException(409, "当前状态不允许修改：" + ExamVO.labelOfStatus(exam.getStatus()));
        }
        Exam patch = new Exam();
        patch.setId(id);
        patch.setTitle(request.getTitle().trim());
        patch.setStartTime(request.getStartTime());
        patch.setDurationMin(request.getDurationMin());
        patch.setAutoStart(Boolean.TRUE.equals(request.getAutoStart()) ? 1 : 0);
        patch.setExamPass(request.getExamPass());
        patch.setUpdatedAt(LocalDateTime.now());
        examMapper.updateById(patch);
    }

    @Transactional
    public void delete(Long id, Long teacherId, boolean admin) {
        Exam exam = getOwned(id, teacherId, admin);
        ExamStatus status = ExamStatus.of(exam.getStatus());
        if (status != ExamStatus.DRAFT && status != ExamStatus.ARCHIVED) {
            throw new BusinessException(409, "只有草稿或已归档的考试可以删除");
        }
        examStudentMapper.delete(new LambdaQueryWrapper<ExamStudent>()
                .eq(ExamStudent::getExamId, id));
        examMapper.deleteById(id);
    }

    @Transactional
    public void ready(Long id, Long teacherId, boolean admin) {
        Exam exam = getOwned(id, teacherId, admin);
        if (ExamStatus.of(exam.getStatus()) != ExamStatus.DRAFT) {
            throw new BusinessException(409, "只有草稿状态才能置为就绪");
        }
        Long students = examStudentMapper.selectCount(new LambdaQueryWrapper<ExamStudent>()
                .eq(ExamStudent::getExamId, id));
        if (students == null || students == 0) {
            throw new BusinessException(422, "请先导入考生名单");
        }
        updateStatus(id, ExamStatus.READY, null);
    }

    @Transactional
    public void start(Long id, Long teacherId, boolean admin) {
        Exam exam = getOwned(id, teacherId, admin);
        ExamStatus status = ExamStatus.of(exam.getStatus());
        if (status != ExamStatus.READY && status != ExamStatus.DRAFT) {
            throw new BusinessException(409, "只有草稿或就绪状态才能开考");
        }
        int timegap = Integer.parseInt(configService.get("exam.timegap.minutes", "15"));
        long diff = Math.abs(Duration.between(LocalDateTime.now(), exam.getStartTime()).toMinutes());
        if (diff > timegap) {
            throw new BusinessException(422,
                    "距离考试开始时间还有/已过 " + diff + " 分钟，超过允许偏差 " + timegap + " 分钟");
        }

        Long running = examMapper.selectCount(new LambdaQueryWrapper<Exam>()
                .isNotNull(Exam::getRunningFlag).ne(Exam::getId, id));
        if (running != null && running > 0) {
            throw new BusinessException(409, "已有其他考试正在进行中，同一时间只允许一场");
        }

        LambdaUpdateWrapper<Exam> update = new LambdaUpdateWrapper<Exam>()
                .eq(Exam::getId, id)
                .set(Exam::getStatus, ExamStatus.RUNNING.name())
                .set(Exam::getRunningFlag, id)
                .set(Exam::getUpdatedAt, LocalDateTime.now())
                .setSql("version = version + 1");
        if (examMapper.update(null, update) == 0) {
            throw new BusinessException(409, "状态已变化，请刷新后重试");
        }
        log.info("考试开考: id={}, title={}", id, exam.getTitle());
    }

    @Transactional
    public void finish(Long id, Long teacherId, boolean admin) {
        Exam exam = getOwned(id, teacherId, admin);
        if (ExamStatus.of(exam.getStatus()) != ExamStatus.RUNNING) {
            throw new BusinessException(409, "只有进行中的考试可以结束");
        }
        updateStatus(id, ExamStatus.FINISHED, null);
        log.info("考试结束: id={}", id);
    }

    private void updateStatus(Long id, ExamStatus status, Long runningFlag) {
        LambdaUpdateWrapper<Exam> update = new LambdaUpdateWrapper<Exam>()
                .eq(Exam::getId, id)
                .set(Exam::getStatus, status.name())
                .set(Exam::getRunningFlag, runningFlag)
                .set(Exam::getUpdatedAt, LocalDateTime.now())
                .setSql("version = version + 1");
        examMapper.update(null, update);
    }

    private void ensureNoRunning(ExamMode mode) {
        // 目前不限制创建，仅在开考时限制；保留方法便于后续扩展
    }
}
