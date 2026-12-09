package com.henu.exam.exam;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.henu.exam.entity.Exam;
import com.henu.exam.mapper.ExamMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * 考试自动状态迁移（设计文档 4.3）：
 * 1. READY + auto_start=1 且已到时间 → RUNNING（同一时间只允许一场）
 * 2. RUNNING 且超过结束时间 → FINISHED
 *
 * 每 30 秒扫一次；更新条件带上原状态，天然幂等。
 */
@Component
public class ExamScheduler {

    private static final Logger log = LoggerFactory.getLogger(ExamScheduler.class);

    private final ExamMapper examMapper;
    private final com.henu.exam.notify.NoticeSender noticeSender;

    /** 已经提醒过的考试，避免每 30 秒重复推一次 */
    private final Set<Long> reminded = ConcurrentHashMap.newKeySet();

    public ExamScheduler(ExamMapper examMapper, com.henu.exam.notify.NoticeSender noticeSender) {
        this.examMapper = examMapper;
        this.noticeSender = noticeSender;
    }

    @Scheduled(fixedDelay = 30_000, initialDelay = 10_000)
    public void tick() {
        try {
            autoStart();
            autoFinish();
            remind();
        } catch (Exception e) {
            log.warn("考试定时任务异常: {}", e.getMessage());
        }
    }

    private void autoStart() {
        LocalDateTime now = LocalDateTime.now();
        Long running = examMapper.selectCount(new LambdaQueryWrapper<Exam>()
                .isNotNull(Exam::getRunningFlag));
        if (running != null && running > 0) {
            return;
        }
        List<Exam> candidates = examMapper.selectList(new LambdaQueryWrapper<Exam>()
                .eq(Exam::getStatus, ExamStatus.READY.name())
                .eq(Exam::getAutoStart, 1)
                .le(Exam::getStartTime, now)
                .orderByAsc(Exam::getStartTime)
                .last("limit 1"));
        for (Exam exam : candidates) {
            int updated = examMapper.update(null, new LambdaUpdateWrapper<Exam>()
                    .eq(Exam::getId, exam.getId())
                    .eq(Exam::getStatus, ExamStatus.READY.name())
                    .set(Exam::getStatus, ExamStatus.RUNNING.name())
                    .set(Exam::getRunningFlag, exam.getId())
                    .set(Exam::getUpdatedAt, now)
                    .setSql("version = version + 1"));
            if (updated > 0) {
                log.info("自动开考: id={}, title={}", exam.getId(), exam.getTitle());
                noticeSender.examStarted(exam.getId(), exam.getTitle());
            }
        }
    }

    /** 剩余不足 5 分钟时提醒一次 */
    private void remind() {
        LocalDateTime now = LocalDateTime.now();
        List<Exam> running = examMapper.selectList(new LambdaQueryWrapper<Exam>()
                .eq(Exam::getStatus, ExamStatus.RUNNING.name()));
        for (Exam exam : running) {
            if (reminded.contains(exam.getId())) {
                continue;
            }
            LocalDateTime end = exam.getStartTime().plusMinutes(exam.getDurationMin());
            long remain = Duration.between(now, end).toMinutes();
            if (remain > 0 && remain <= 5) {
                reminded.add(exam.getId());
                log.info("考试提醒: id={}, 剩余 {} 分钟", exam.getId(), remain);
                noticeSender.examRemind(exam.getId(), exam.getTitle(), remain);
            }
        }
    }

    private void autoFinish() {
        LocalDateTime now = LocalDateTime.now();
        List<Exam> running = examMapper.selectList(new LambdaQueryWrapper<Exam>()
                .eq(Exam::getStatus, ExamStatus.RUNNING.name()));
        for (Exam exam : running) {
            LocalDateTime end = exam.getStartTime().plusMinutes(exam.getDurationMin());
            if (now.isAfter(end)) {
                int updated = examMapper.update(null, new LambdaUpdateWrapper<Exam>()
                        .eq(Exam::getId, exam.getId())
                        .eq(Exam::getStatus, ExamStatus.RUNNING.name())
                        .set(Exam::getStatus, ExamStatus.FINISHED.name())
                        .set(Exam::getRunningFlag, null)
                        .set(Exam::getUpdatedAt, now)
                        .setSql("version = version + 1"));
                if (updated > 0) {
                    log.info("自动结束: id={}, title={}", exam.getId(), exam.getTitle());
                    noticeSender.examFinished(exam.getId(), exam.getTitle());
                    reminded.remove(exam.getId());
                }
            }
        }
    }
}
