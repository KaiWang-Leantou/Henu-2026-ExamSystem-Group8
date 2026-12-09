package com.henu.exam.grading;

import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.henu.exam.admin.AdminConfigService;
import com.henu.exam.common.BusinessException;
import com.henu.exam.entity.Answer;
import com.henu.exam.entity.Exam;
import com.henu.exam.entity.ExamQuestion;
import com.henu.exam.entity.ExamStudent;
import com.henu.exam.entity.Question;
import com.henu.exam.entity.Score;
import com.henu.exam.exam.ExamService;
import com.henu.exam.exam.ExamStatus;
import com.henu.exam.mapper.AnswerMapper;
import com.henu.exam.mapper.ExamQuestionMapper;
import com.henu.exam.mapper.ExamStudentMapper;
import com.henu.exam.mapper.QuestionMapper;
import com.henu.exam.mapper.ScoreMapper;
import com.henu.exam.question.QuestionService;
import com.henu.exam.question.QuestionType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class GradingService {

    private static final Logger log = LoggerFactory.getLogger(GradingService.class);

    private final ExamService examService;
    private final ExamStudentMapper examStudentMapper;
    private final ExamQuestionMapper examQuestionMapper;
    private final QuestionMapper questionMapper;
    private final AnswerMapper answerMapper;
    private final ScoreMapper scoreMapper;
    private final QuestionService questionService;
    private final AdminConfigService configService;
    private final ObjectMapper objectMapper;

    public GradingService(ExamService examService, ExamStudentMapper examStudentMapper,
                          ExamQuestionMapper examQuestionMapper, QuestionMapper questionMapper,
                          AnswerMapper answerMapper, ScoreMapper scoreMapper,
                          QuestionService questionService, AdminConfigService configService,
                          ObjectMapper objectMapper) {
        this.examService = examService;
        this.examStudentMapper = examStudentMapper;
        this.examQuestionMapper = examQuestionMapper;
        this.questionMapper = questionMapper;
        this.answerMapper = answerMapper;
        this.scoreMapper = scoreMapper;
        this.questionService = questionService;
        this.configService = configService;
        this.objectMapper = objectMapper;
    }

    /** 自动判客观题；主观题留待人工。 */
    @Transactional
    public Map<String, Object> autoGrade(Long examId, Long teacherId, boolean admin) {
        Exam exam = requireGradable(examId, teacherId, admin);
        String multiMode = configService.get("grading.multi.mode", "half");

        List<ExamQuestion> items = examQuestionMapper.selectList(new LambdaQueryWrapper<ExamQuestion>()
                .eq(ExamQuestion::getExamId, examId)
                .orderByAsc(ExamQuestion::getSortOrder));
        Map<Long, Question> questions = new LinkedHashMap<>();
        if (!items.isEmpty()) {
            for (Question q : questionMapper.selectBatchIds(
                    items.stream().map(ExamQuestion::getQuestionId).toList())) {
                questions.put(q.getId(), q);
            }
        }

        List<ExamStudent> students = examStudentMapper.selectList(
                new LambdaQueryWrapper<ExamStudent>().eq(ExamStudent::getExamId, examId));

        int graded = 0;
        for (ExamStudent student : students) {
            for (ExamQuestion item : items) {
                Question q = questions.get(item.getQuestionId());
                if (q == null) {
                    continue;
                }
                QuestionType type = QuestionType.of(q.getQtype());
                if (type == null || !type.isObjective()) {
                    continue;
                }
                List<String> key = questionService.readAnswers(q.getAnswerJson());
                List<String> answer = loadAnswer(examId, student.getId(), q.getId());
                BigDecimal got = AnswerMatcher.match(type, item.getScore(), key, answer, multiMode);
                upsertScore(examId, student.getId(), q.getId(), got, null, null);
                graded++;
            }
            refreshTotal(examId, student.getId());
        }

        int pending = countPending(examId);
        if (pending == 0) {
            markAllGraded(examId);
        }
        if (ExamStatus.FINISHED.name().equals(exam.getStatus())) {
            updateExamStatus(examId, ExamStatus.GRADING);
        }

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("gradedItems", graded);
        data.put("students", students.size());
        data.put("pending", pending);
        log.info("自动判分完成: exam={}, 判分条目={}, 待人工={}", examId, graded, pending);
        return data;
    }

    /** 待人工批阅的主观题作答。 */
    public List<Map<String, Object>> pending(Long examId, Long teacherId, boolean admin) {
        requireGradable(examId, teacherId, admin);
        List<Map<String, Object>> rows = new ArrayList<>();
        List<ExamQuestion> items = examQuestionMapper.selectList(new LambdaQueryWrapper<ExamQuestion>()
                .eq(ExamQuestion::getExamId, examId)
                .orderByAsc(ExamQuestion::getSortOrder));
        Map<Long, Question> questions = new LinkedHashMap<>();
        if (!items.isEmpty()) {
            for (Question q : questionMapper.selectBatchIds(
                    items.stream().map(ExamQuestion::getQuestionId).toList())) {
                questions.put(q.getId(), q);
            }
        }
        Map<Long, ExamStudent> students = new LinkedHashMap<>();
        for (ExamStudent s : examStudentMapper.selectList(
                new LambdaQueryWrapper<ExamStudent>().eq(ExamStudent::getExamId, examId))) {
            students.put(s.getId(), s);
        }
        for (ExamQuestion item : items) {
            Question q = questions.get(item.getQuestionId());
            if (q == null) {
                continue;
            }
            QuestionType type = QuestionType.of(q.getQtype());
            if (type == null || type.isObjective()) {
                continue;
            }
            for (ExamStudent student : students.values()) {
                if (hasScore(examId, student.getId(), q.getId())) {
                    continue;
                }
                List<String> answer = loadAnswer(examId, student.getId(), q.getId());
                Map<String, Object> row = new LinkedHashMap<>();
                row.put("studentId", student.getId());
                row.put("sno", student.getSno());
                row.put("sname", student.getSname());
                row.put("questionId", q.getId());
                row.put("qtype", q.getQtype());
                row.put("stem", q.getStem());
                row.put("maxScore", item.getScore());
                row.put("answer", String.join("\n", answer));
                rows.add(row);
            }
        }
        return rows;
    }

    /** 人工给分。 */
    @Transactional
    public void gradeOne(Long examId, Long studentId, Long questionId, BigDecimal score,
                         String comment, Long teacherId, boolean admin) {
        requireGradable(examId, teacherId, admin);
        ExamQuestion item = examQuestionMapper.selectOne(new LambdaQueryWrapper<ExamQuestion>()
                .eq(ExamQuestion::getExamId, examId)
                .eq(ExamQuestion::getQuestionId, questionId)
                .last("limit 1"));
        if (item == null) {
            throw new BusinessException(404, "该题不在本场考试中");
        }
        BigDecimal value = score == null ? BigDecimal.ZERO : score;
        if (value.signum() < 0) {
            throw new BusinessException(422, "分数不能为负");
        }
        if (value.compareTo(item.getScore()) > 0) {
            throw new BusinessException(422, "分数不能超过该题满分 " + item.getScore());
        }
        upsertScore(examId, studentId, questionId, value, teacherId, comment);
        refreshTotal(examId, studentId);
        if (countPending(examId) == 0) {
            markAllGraded(examId);
        }
    }

    /** FILE 模式：直接给某学生总分。 */
    @Transactional
    public void setTotal(Long examId, Long studentId, BigDecimal total, String comment,
                         Long teacherId, boolean admin) {
        requireGradable(examId, teacherId, admin);
        ExamStudent student = examStudentMapper.selectById(studentId);
        if (student == null || !student.getExamId().equals(examId)) {
            throw new BusinessException(404, "考生不存在");
        }
        BigDecimal value = total == null ? BigDecimal.ZERO : total;
        if (value.signum() < 0) {
            throw new BusinessException(422, "分数不能为负");
        }
        ExamStudent patch = new ExamStudent();
        patch.setId(studentId);
        patch.setTotalScore(value);
        patch.setGradedAt(LocalDateTime.now());
        examStudentMapper.updateById(patch);
    }
    /** 导出成绩单 xlsx（带表头样式、冻结首行、自动筛选）。 */
    public byte[] exportScoresXlsx(Long examId, Long teacherId, boolean admin) throws IOException {
        Exam exam = examService.getOwned(examId, teacherId, admin);
        List<ExamStudent> students = examStudentMapper.selectList(
                new LambdaQueryWrapper<ExamStudent>()
                        .eq(ExamStudent::getExamId, examId)
                        .orderByAsc(ExamStudent::getSclass)
                        .orderByAsc(ExamStudent::getSno));
        Map<Long, BigDecimal> totals = totalsOf(examId);
        BigDecimal fullScore = fullScoreOf(examId);

        List<String> columns = List.of("学号", "姓名", "班级", "座位号", "状态",
                "得分", "满分", "交卷时间", "批阅时间");
        List<Integer> widths = List.of(14, 10, 14, 8, 8, 8, 8, 20, 20);
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

        List<List<String>> rows = new ArrayList<>();
        for (ExamStudent s : students) {
            BigDecimal total = totals.get(s.getId());
            if (total == null) {
                total = s.getTotalScore() == null ? BigDecimal.ZERO : s.getTotalScore();
            }
            rows.add(List.of(
                    nz(s.getSno()), nz(s.getSname()), nz(s.getSclass()), nz(s.getSeatNo()),
                    statusLabel(s.getStatus()),
                    total.stripTrailingZeros().toPlainString(),
                    fullScore.signum() == 0 ? "" : fullScore.stripTrailingZeros().toPlainString(),
                    s.getSubmittedAt() == null ? "" : s.getSubmittedAt().format(fmt),
                    s.getGradedAt() == null ? "" : s.getGradedAt().format(fmt)));
        }

        List<String> footer = List.of(
                "考试名称：" + exam.getTitle(),
                "导出时间：" + LocalDateTime.now().format(fmt));
        return com.henu.exam.excel.ScoreXlsxWriter.write(
                columns, widths, rows, exam.getTitle(), footer);
    }

    private static String nz(String v) {
        return v == null ? "" : v;
    }

    private Map<Long, BigDecimal> totalsOf(Long examId) {
        Map<Long, BigDecimal> totals = new LinkedHashMap<>();
        for (Score s : scoreMapper.selectList(new LambdaQueryWrapper<Score>()
                .eq(Score::getExamId, examId))) {
            totals.merge(s.getStudentId(), s.getScore() == null ? BigDecimal.ZERO : s.getScore(),
                    BigDecimal::add);
        }
        return totals;
    }

    private BigDecimal fullScoreOf(Long examId) {
        BigDecimal fullScore = BigDecimal.ZERO;
        for (ExamQuestion item : examQuestionMapper.selectList(
                new LambdaQueryWrapper<ExamQuestion>().eq(ExamQuestion::getExamId, examId))) {
            fullScore = fullScore.add(item.getScore() == null ? BigDecimal.ZERO : item.getScore());
        }
        return fullScore;
    }

    /** 导出成绩单 CSV（Excel 可直接打开；带 UTF-8 BOM 以防中文乱码）。 */
    public String exportScoresCsv(Long examId, Long teacherId, boolean admin) {
        Exam exam = examService.getOwned(examId, teacherId, admin);
        List<ExamStudent> students = examStudentMapper.selectList(
                new LambdaQueryWrapper<ExamStudent>()
                        .eq(ExamStudent::getExamId, examId)
                        .orderByAsc(ExamStudent::getSclass)
                        .orderByAsc(ExamStudent::getSno));
        Map<Long, BigDecimal> totals = new LinkedHashMap<>();
        for (Score s : scoreMapper.selectList(new LambdaQueryWrapper<Score>()
                .eq(Score::getExamId, examId))) {
            totals.merge(s.getStudentId(), s.getScore() == null ? BigDecimal.ZERO : s.getScore(),
                    BigDecimal::add);
        }
        BigDecimal fullScore = BigDecimal.ZERO;
        for (ExamQuestion item : examQuestionMapper.selectList(
                new LambdaQueryWrapper<ExamQuestion>().eq(ExamQuestion::getExamId, examId))) {
            fullScore = fullScore.add(item.getScore() == null ? BigDecimal.ZERO : item.getScore());
        }

        StringBuilder sb = new StringBuilder();
        sb.append('\uFEFF');
        sb.append("学号,姓名,班级,座位号,状态,得分,满分,交卷时间,批阅时间\n");
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
        for (ExamStudent s : students) {
            BigDecimal total = totals.get(s.getId());
            if (total == null) {
                total = s.getTotalScore() == null ? BigDecimal.ZERO : s.getTotalScore();
            }
            sb.append(csv(s.getSno())).append(',')
                    .append(csv(s.getSname())).append(',')
                    .append(csv(s.getSclass())).append(',')
                    .append(csv(s.getSeatNo())).append(',')
                    .append(csv(statusLabel(s.getStatus()))).append(',')
                    .append(total.stripTrailingZeros().toPlainString()).append(',')
                    .append(fullScore.signum() == 0 ? "" : fullScore.stripTrailingZeros().toPlainString()).append(',')
                    .append(csv(s.getSubmittedAt() == null ? "" : s.getSubmittedAt().format(fmt))).append(',')
                    .append(csv(s.getGradedAt() == null ? "" : s.getGradedAt().format(fmt))).append('\n');
        }
        sb.append('\n');
        sb.append("考试名称,").append(csv(exam.getTitle())).append('\n');
        sb.append("导出时间,").append(LocalDateTime.now().format(fmt)).append('\n');
        return sb.toString();
    }

    private static String csv(String raw) {
        if (raw == null) {
            return "";
        }
        String v = raw.replace("\"", "\"\"");
        return "\"" + v + "\"";
    }

    private static String statusLabel(String status) {
        if (status == null) {
            return "";
        }
        return switch (status) {
            case "SUBMITTED" -> "已交卷";
            case "LOGGED_IN" -> "已登录";
            default -> "未登录";
        };
    }

    public Map<String, Object> scores(Long examId, Long teacherId, boolean admin) {
        Exam exam = examService.getOwned(examId, teacherId, admin);
        List<ExamStudent> students = examStudentMapper.selectList(
                new LambdaQueryWrapper<ExamStudent>()
                        .eq(ExamStudent::getExamId, examId)
                        .orderByAsc(ExamStudent::getSno));
        Map<Long, BigDecimal> totals = new LinkedHashMap<>();
        for (Score s : scoreMapper.selectList(new LambdaQueryWrapper<Score>()
                .eq(Score::getExamId, examId))) {
            totals.merge(s.getStudentId(), s.getScore() == null ? BigDecimal.ZERO : s.getScore(),
                    BigDecimal::add);
        }
        BigDecimal totalScore = BigDecimal.ZERO;
        for (ExamQuestion item : examQuestionMapper.selectList(
                new LambdaQueryWrapper<ExamQuestion>().eq(ExamQuestion::getExamId, examId))) {
            totalScore = totalScore.add(item.getScore() == null ? BigDecimal.ZERO : item.getScore());
        }

        List<Map<String, Object>> rows = new ArrayList<>();
        for (ExamStudent s : students) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("studentId", s.getId());
            row.put("sno", s.getSno());
            row.put("sname", s.getSname());
            row.put("status", s.getStatus());
            BigDecimal autoTotal = totals.get(s.getId());
            BigDecimal manual = s.getTotalScore() == null ? BigDecimal.ZERO : s.getTotalScore();
            row.put("totalScore", autoTotal != null ? autoTotal : manual);
            row.put("submittedAt", s.getSubmittedAt());
            row.put("gradedAt", s.getGradedAt());
            rows.add(row);
        }
        Map<String, Object> meta = new LinkedHashMap<>();
        meta.put("fullScore", totalScore);
        meta.put("published", ExamStatus.DONE.name().equals(exam.getStatus()));
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("meta", meta);
        result.put("rows", rows);
        return result;
    }

    /** 发布成绩：所有主观题批完才能发布。 */
    @Transactional
    public void publish(Long examId, Long teacherId, boolean admin) {
        requireGradable(examId, teacherId, admin);
        int pending = countPending(examId);
        if (pending > 0) {
            throw new BusinessException(422, "还有 " + pending + " 份主观题未批阅，不能发布");
        }
        List<ExamStudent> students = examStudentMapper.selectList(
                new LambdaQueryWrapper<ExamStudent>().eq(ExamStudent::getExamId, examId));
        boolean hasQuestions = examQuestionMapper.selectCount(
                new LambdaQueryWrapper<ExamQuestion>().eq(ExamQuestion::getExamId, examId)) > 0;
        for (ExamStudent s : students) {
            if (hasQuestions) {
                refreshTotal(examId, s.getId());
            }
        }
        markAllGraded(examId);
        updateExamStatus(examId, ExamStatus.DONE);
    }

    // ---------------- 内部 ----------------

    private Exam requireGradable(Long examId, Long teacherId, boolean admin) {
        Exam exam = examService.getOwned(examId, teacherId, admin);
        ExamStatus status = ExamStatus.of(exam.getStatus());
        if (status == ExamStatus.RUNNING || status == ExamStatus.READY
                || status == ExamStatus.DRAFT) {
            throw new BusinessException(409, "考试尚未结束，不能判分");
        }
        return exam;
    }

    private List<String> loadAnswer(Long examId, Long studentId, Long questionId) {
        Answer answer = answerMapper.selectOne(new LambdaQueryWrapper<Answer>()
                .eq(Answer::getExamId, examId)
                .eq(Answer::getStudentId, studentId)
                .eq(Answer::getQuestionId, questionId)
                .last("limit 1"));
        if (answer == null || answer.getContentJson() == null) {
            return List.of();
        }
        try {
            return objectMapper.readValue(answer.getContentJson(), new TypeReference<List<String>>() {
            });
        } catch (Exception e) {
            return List.of();
        }
    }

    private boolean hasScore(Long examId, Long studentId, Long questionId) {
        Long n = scoreMapper.selectCount(new LambdaQueryWrapper<Score>()
                .eq(Score::getExamId, examId)
                .eq(Score::getStudentId, studentId)
                .eq(Score::getQuestionId, questionId));
        return n != null && n > 0;
    }

    private void upsertScore(Long examId, Long studentId, Long questionId, BigDecimal value,
                             Long gradedBy, String comment) {
        Score existing = scoreMapper.selectOne(new LambdaQueryWrapper<Score>()
                .eq(Score::getExamId, examId)
                .eq(Score::getStudentId, studentId)
                .eq(Score::getQuestionId, questionId)
                .last("limit 1"));
        if (existing == null) {
            Score score = new Score();
            score.setExamId(examId);
            score.setStudentId(studentId);
            score.setQuestionId(questionId);
            score.setScore(value);
            score.setGradedBy(gradedBy);
            score.setGradedAt(LocalDateTime.now());
            score.setComment(comment);
            scoreMapper.insert(score);
        } else {
            Score patch = new Score();
            patch.setId(existing.getId());
            patch.setScore(value);
            patch.setGradedBy(gradedBy);
            patch.setGradedAt(LocalDateTime.now());
            patch.setComment(comment);
            scoreMapper.updateById(patch);
        }
    }

    private void refreshTotal(Long examId, Long studentId) {
        List<Score> scores = scoreMapper.selectList(new LambdaQueryWrapper<Score>()
                .eq(Score::getExamId, examId)
                .eq(Score::getStudentId, studentId));
        BigDecimal total = BigDecimal.ZERO;
        for (Score s : scores) {
            total = total.add(s.getScore() == null ? BigDecimal.ZERO : s.getScore());
        }
        ExamStudent patch = new ExamStudent();
        patch.setId(studentId);
        patch.setTotalScore(total);
        examStudentMapper.updateById(patch);
    }

    private int countPending(Long examId) {
        return pending(examId, null, true).size();
    }


    private void markAllGraded(Long examId) {
        for (ExamStudent s : examStudentMapper.selectList(
                new LambdaQueryWrapper<ExamStudent>().eq(ExamStudent::getExamId, examId))) {
            ExamStudent patch = new ExamStudent();
            patch.setId(s.getId());
            patch.setGradedAt(LocalDateTime.now());
            examStudentMapper.updateById(patch);
        }
    }

    private void updateExamStatus(Long examId, ExamStatus status) {
        examService.updateStatusDirect(examId, status.name());
    }
}
