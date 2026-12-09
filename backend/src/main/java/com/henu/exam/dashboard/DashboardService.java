package com.henu.exam.dashboard;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.henu.exam.entity.Exam;
import com.henu.exam.entity.ExamQuestion;
import com.henu.exam.entity.ExamStudent;
import com.henu.exam.exam.ExamStatus;
import com.henu.exam.mapper.ExamMapper;
import com.henu.exam.mapper.ExamQuestionMapper;
import com.henu.exam.mapper.ExamStudentMapper;
import org.springframework.stereotype.Service;

/**
 * 数据看板汇总。
 *
 * 口径说明（务必与前端一致）：
 *  - 统计单元是「考生-考试」行（exam_student），同一个人参加多场考试会重复计数；
 *  - 平均分/分布只统计「已批阅」（graded_at 非空且有总分）的行；
 *  - 分数按各场考试的满分折合百分制后再统计，避免不同满分混算；
 *  - sclass 为自由文本，按原样分组（导入时已做 trim 与空格合并）。
 */
@Service
public class DashboardService {

    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("MM-dd");

    private final ExamMapper examMapper;
    private final ExamStudentMapper examStudentMapper;
    private final ExamQuestionMapper examQuestionMapper;

    public DashboardService(ExamMapper examMapper, ExamStudentMapper examStudentMapper,
                            ExamQuestionMapper examQuestionMapper) {
        this.examMapper = examMapper;
        this.examStudentMapper = examStudentMapper;
        this.examQuestionMapper = examQuestionMapper;
    }

    public Map<String, Object> overview(Long teacherId, boolean admin, int days, String sclass) {
        int span = days <= 0 ? 0 : Math.min(days, 365);
        LocalDateTime since = span == 0 ? null : LocalDate.now().minusDays(span - 1L).atStartOfDay();

        LambdaQueryWrapper<Exam> examQuery = new LambdaQueryWrapper<Exam>()
                .ne(Exam::getStatus, ExamStatus.ARCHIVED.name())
                .orderByAsc(Exam::getStartTime);
        if (!admin) {
            examQuery.eq(Exam::getTeacherId, teacherId);
        }
        if (since != null) {
            examQuery.ge(Exam::getStartTime, since);
        }
        List<Exam> exams = examMapper.selectList(examQuery);
        List<Long> examIds = exams.stream().map(Exam::getId).toList();

        List<ExamStudent> students = examIds.isEmpty() ? List.of()
                : examStudentMapper.selectList(new LambdaQueryWrapper<ExamStudent>()
                        .in(ExamStudent::getExamId, examIds)
                        .orderByAsc(ExamStudent::getSclass)
                        .orderByAsc(ExamStudent::getSno));
        if (sclass != null && !sclass.isBlank()) {
            students = students.stream()
                    .filter(s -> sclass.trim().equals(s.getSclass()))
                    .toList();
        }

        Map<Long, BigDecimal> fullScores = fullScoreOf(examIds);
        Map<Long, Long> participantsByExam = students.stream()
                .collect(Collectors.groupingBy(ExamStudent::getExamId, Collectors.counting()));

        // ---------- 汇总卡片 ----------
        long running = exams.stream().filter(e -> ExamStatus.RUNNING.name().equals(e.getStatus())).count();
        long pending = exams.stream().filter(e -> {
            String s = e.getStatus();
            return ExamStatus.FINISHED.name().equals(s) || ExamStatus.GRADING.name().equals(s);
        }).count();
        long submitted = students.stream().filter(s -> "SUBMITTED".equals(s.getStatus())).count();

        List<BigDecimal> normalized = new ArrayList<>();
        for (ExamStudent s : students) {
            BigDecimal full = fullScores.getOrDefault(s.getExamId(), BigDecimal.ZERO);
            if (s.getTotalScore() == null || s.getGradedAt() == null) {
                continue;
            }
            BigDecimal score = s.getTotalScore();
            BigDecimal norm = full.signum() > 0
                    ? score.multiply(BigDecimal.valueOf(100)).divide(full, 2, RoundingMode.HALF_UP)
                    : score;
            normalized.add(norm);
        }
        BigDecimal avg = normalized.isEmpty() ? BigDecimal.ZERO
                : normalized.stream().reduce(BigDecimal.ZERO, BigDecimal::add)
                        .divide(BigDecimal.valueOf(normalized.size()), 1, RoundingMode.HALF_UP);
        long passCount = normalized.stream().filter(v -> v.compareTo(BigDecimal.valueOf(60)) >= 0).count();

        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("examCount", exams.size());
        summary.put("runningCount", running);
        summary.put("pendingCount", pending);
        summary.put("participantCount", students.size());
        summary.put("submittedCount", submitted);
        summary.put("submitRate", students.isEmpty() ? 0
                : Math.round(submitted * 100.0 / students.size()));
        summary.put("gradedCount", normalized.size());
        summary.put("avgScore", avg);
        summary.put("passRate", normalized.isEmpty() ? 0
                : Math.round(passCount * 100.0 / normalized.size()));

        // ---------- 趋势 ----------
        List<Map<String, Object>> trend = new ArrayList<>();
        int trendDays = span == 0 ? 30 : span;
        for (int i = trendDays - 1; i >= 0; i--) {
            LocalDate day = LocalDate.now().minusDays(i);
            long examCount = exams.stream()
                    .filter(e -> e.getStartTime() != null && e.getStartTime().toLocalDate().equals(day))
                    .count();
            long people = students.stream()
                    .filter(s -> {
                        Exam e = exams.stream().filter(x -> x.getId().equals(s.getExamId()))
                                .findFirst().orElse(null);
                        return e != null && e.getStartTime() != null
                                && e.getStartTime().toLocalDate().equals(day);
                    })
                    .count();
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("date", day.format(DAY));
            row.put("exams", examCount);
            row.put("students", people);
            trend.add(row);
        }

        // ---------- 成绩分布（折合百分制） ----------
        String[] labels = {"0-59", "60-69", "70-79", "80-89", "90-100"};
        int[] buckets = new int[5];
        for (BigDecimal v : normalized) {
            double d = v.doubleValue();
            if (d < 60) {
                buckets[0]++;
            } else if (d < 70) {
                buckets[1]++;
            } else if (d < 80) {
                buckets[2]++;
            } else if (d < 90) {
                buckets[3]++;
            } else {
                buckets[4]++;
            }
        }
        List<Map<String, Object>> distribution = new ArrayList<>();
        for (int i = 0; i < labels.length; i++) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("range", labels[i]);
            row.put("count", buckets[i]);
            distribution.add(row);
        }

        // ---------- 班级平均分 Top10 ----------
        Map<String, List<BigDecimal>> byClass = new LinkedHashMap<>();
        for (ExamStudent s : students) {
            String klass = s.getSclass() == null || s.getSclass().isBlank() ? "未分班" : s.getSclass();
            if (s.getTotalScore() == null || s.getGradedAt() == null) {
                continue;
            }
            BigDecimal full = fullScores.getOrDefault(s.getExamId(), BigDecimal.ZERO);
            BigDecimal norm = full.signum() > 0
                    ? s.getTotalScore().multiply(BigDecimal.valueOf(100)).divide(full, 2, RoundingMode.HALF_UP)
                    : s.getTotalScore();
            byClass.computeIfAbsent(klass, k -> new ArrayList<>()).add(norm);
        }
        List<Map<String, Object>> classAvg = byClass.entrySet().stream()
                .map(e -> {
                    Map<String, Object> row = new LinkedHashMap<>();
                    BigDecimal sum = e.getValue().stream().reduce(BigDecimal.ZERO, BigDecimal::add);
                    row.put("sclass", e.getKey());
                    row.put("avg", sum.divide(BigDecimal.valueOf(e.getValue().size()), 1, RoundingMode.HALF_UP));
                    row.put("count", e.getValue().size());
                    return row;
                })
                .sorted(Comparator.comparing((Map<String, Object> m) -> (Integer) m.get("count")).reversed())
                .limit(10)
                .toList();

        // ---------- 班级下拉（不受时间/班级筛选影响，始终给全量） ----------
        Set<String> classes = new LinkedHashSet<>();
        List<Exam> allExams = examMapper.selectList(new LambdaQueryWrapper<Exam>()
                .select(Exam::getId)
                .ne(Exam::getStatus, ExamStatus.ARCHIVED.name())
                .eq(!admin, Exam::getTeacherId, teacherId));
        if (!allExams.isEmpty()) {
            for (ExamStudent s : examStudentMapper.selectList(new LambdaQueryWrapper<ExamStudent>()
                    .in(ExamStudent::getExamId, allExams.stream().map(Exam::getId).toList())
                    .select(ExamStudent::getSclass))) {
                if (s.getSclass() != null && !s.getSclass().isBlank()) {
                    classes.add(s.getSclass());
                }
            }
        }

        // ---------- 最近考试 ----------
        List<Map<String, Object>> recent = exams.stream()
                .sorted(Comparator.comparing(Exam::getStartTime,
                        Comparator.nullsLast(Comparator.reverseOrder())))
                .limit(5)
                .map(e -> {
                    Map<String, Object> row = new LinkedHashMap<>();
                    row.put("id", e.getId());
                    row.put("title", e.getTitle());
                    row.put("mode", e.getMode());
                    row.put("status", e.getStatus());
                    row.put("studentCount", participantsByExam.getOrDefault(e.getId(), 0L));
                    row.put("startTime", e.getStartTime() == null ? null : e.getStartTime().toString());
                    return row;
                })
                .toList();

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("summary", summary);
        data.put("trend", trend);
        data.put("distribution", distribution);
        data.put("classAvg", classAvg);
        data.put("classes", new ArrayList<>(classes));
        data.put("recent", recent);
        return data;
    }

    private Map<Long, BigDecimal> fullScoreOf(List<Long> examIds) {
        Map<Long, BigDecimal> result = new LinkedHashMap<>();
        if (examIds.isEmpty()) {
            return result;
        }
        for (ExamQuestion item : examQuestionMapper.selectList(new LambdaQueryWrapper<ExamQuestion>()
                .in(ExamQuestion::getExamId, examIds))) {
            BigDecimal score = item.getScore() == null ? BigDecimal.ZERO : item.getScore();
            result.merge(item.getExamId(), score, BigDecimal::add);
        }
        return result;
    }
}
