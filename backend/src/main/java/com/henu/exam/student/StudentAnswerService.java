package com.henu.exam.student;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.henu.exam.common.BusinessException;
import com.henu.exam.common.SessionKeys;
import com.henu.exam.entity.Answer;
import com.henu.exam.entity.Exam;
import com.henu.exam.entity.ExamQuestion;
import com.henu.exam.entity.ExamStudent;
import com.henu.exam.entity.Question;
import com.henu.exam.mapper.AnswerMapper;
import com.henu.exam.mapper.ExamQuestionMapper;
import com.henu.exam.mapper.ExamStudentMapper;
import com.henu.exam.mapper.QuestionMapper;
import com.henu.exam.question.QuestionService;
import com.henu.exam.question.QuestionType;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class StudentAnswerService {

    private final StudentExamService studentExamService;
    private final ExamQuestionMapper examQuestionMapper;
    private final QuestionMapper questionMapper;
    private final AnswerMapper answerMapper;
    private final ExamStudentMapper examStudentMapper;
    private final QuestionService questionService;
    private final ObjectMapper objectMapper;
    private final com.henu.exam.notify.NoticeSender noticeSender;

    public StudentAnswerService(StudentExamService studentExamService,
                                ExamQuestionMapper examQuestionMapper,
                                QuestionMapper questionMapper,
                                AnswerMapper answerMapper,
                                ExamStudentMapper examStudentMapper,
                                QuestionService questionService,
                                ObjectMapper objectMapper,
                                com.henu.exam.notify.NoticeSender noticeSender) {
        this.studentExamService = studentExamService;
        this.examQuestionMapper = examQuestionMapper;
        this.questionMapper = questionMapper;
        this.answerMapper = answerMapper;
        this.examStudentMapper = examStudentMapper;
        this.questionService = questionService;
        this.objectMapper = objectMapper;
        this.noticeSender = noticeSender;
    }

    /** 下发试卷：不含答案。 */
    public Map<String, Object> paper(HttpServletRequest request) {
        Exam exam = studentExamService.requireRunningExam(request);
        List<ExamQuestion> items = examQuestionMapper.selectList(
                new LambdaQueryWrapper<ExamQuestion>()
                        .eq(ExamQuestion::getExamId, exam.getId())
                        .orderByAsc(ExamQuestion::getSortOrder)
                        .orderByAsc(ExamQuestion::getId));
        Map<Long, Question> questions = new LinkedHashMap<>();
        if (!items.isEmpty()) {
            for (Question q : questionMapper.selectBatchIds(
                    items.stream().map(ExamQuestion::getQuestionId).toList())) {
                questions.put(q.getId(), q);
            }
        }

        List<Map<String, Object>> list = new ArrayList<>();
        int total = 0;
        for (ExamQuestion item : items) {
            Question q = questions.get(item.getQuestionId());
            if (q == null) {
                continue;
            }
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("questionId", q.getId());
            row.put("qtype", q.getQtype());
            row.put("typeLabel", QuestionService.labelOf(q.getQtype()));
            row.put("stem", q.getStem());
            row.put("options", questionService.readOptions(q.getOptionsJson()));
            row.put("score", item.getScore());
            row.put("sortOrder", item.getSortOrder());
            list.add(row);
            total += item.getScore() == null ? 0 : item.getScore().intValue();
        }

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("examId", exam.getId());
        data.put("title", exam.getTitle());
        data.put("mode", exam.getMode());
        data.put("count", list.size());
        data.put("totalScore", total);
        data.put("items", list);
        return data;
    }

    /** 已保存的作答，用于断线恢复。 */
    public Map<String, Object> myAnswers(HttpServletRequest request) {
        Exam exam = studentExamService.requireRunningExam(request);
        Long studentId = studentId(request);
        List<Answer> answers = answerMapper.selectList(new LambdaQueryWrapper<Answer>()
                .eq(Answer::getExamId, exam.getId())
                .eq(Answer::getStudentId, studentId));
        Map<String, List<String>> map = new LinkedHashMap<>();
        for (Answer a : answers) {
            map.put(String.valueOf(a.getQuestionId()), readContent(a.getContentJson()));
        }
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("answers", map);
        return data;
    }

    /** 单题保存（自动保存用）。 */
    @Transactional
    public void save(HttpServletRequest request, Long questionId, List<String> answers) {
        Exam exam = studentExamService.requireRunningExam(request);
        Long studentId = studentId(request);
        ensureNotSubmitted(exam.getId(), studentId);
        Question question = requireQuestionInPaper(exam.getId(), questionId);
        validate(question, answers);

        String json = writeContent(answers);
        Answer existing = answerMapper.selectOne(new LambdaQueryWrapper<Answer>()
                .eq(Answer::getExamId, exam.getId())
                .eq(Answer::getStudentId, studentId)
                .eq(Answer::getQuestionId, questionId)
                .last("limit 1"));
        if (existing == null) {
            Answer answer = new Answer();
            answer.setExamId(exam.getId());
            answer.setStudentId(studentId);
            answer.setQuestionId(questionId);
            answer.setContentJson(json);
            answer.setUpdatedAt(LocalDateTime.now());
            answerMapper.insert(answer);
        } else {
            Answer patch = new Answer();
            patch.setId(existing.getId());
            patch.setContentJson(json);
            patch.setUpdatedAt(LocalDateTime.now());
            answerMapper.updateById(patch);
        }
        markLoggedIn(studentId);
    }

    /** 交卷：幂等。 */
    @Transactional
    public Map<String, Object> submit(HttpServletRequest request) {
        Exam exam = studentExamService.requireRunningExam(request);
        Long studentId = studentId(request);
        ExamStudent student = examStudentMapper.selectById(studentId);
        if (student == null) {
            throw new BusinessException(404, "考生名单中找不到你");
        }
        Map<String, Object> data = new LinkedHashMap<>();
        if ("SUBMITTED".equals(student.getStatus())) {
            data.put("submitted", true);
            data.put("alreadySubmitted", true);
            data.put("submittedAt", student.getSubmittedAt());
            return data;
        }
        ExamStudent patch = new ExamStudent();
        patch.setId(studentId);
        patch.setStatus("SUBMITTED");
        patch.setSubmittedAt(LocalDateTime.now());
        examStudentMapper.updateById(patch);
        data.put("submitted", true);
        data.put("alreadySubmitted", false);
        data.put("submittedAt", patch.getSubmittedAt());
        noticeSender.answerSubmitted(exam.getId(), student.getSno(), student.getSname());
        return data;
    }

    private Long studentId(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session == null) {
            throw new BusinessException(401, "未登录");
        }
        Object v = session.getAttribute(SessionKeys.USER_ID);
        if (!(v instanceof Long)) {
            throw new BusinessException(401, "未登录");
        }
        return (Long) v;
    }

    private void ensureNotSubmitted(Long examId, Long studentId) {
        ExamStudent student = examStudentMapper.selectById(studentId);
        if (student != null && "SUBMITTED".equals(student.getStatus())) {
            throw new BusinessException(409, "已交卷，不能再修改答案");
        }
    }

    private Question requireQuestionInPaper(Long examId, Long questionId) {
        Long count = examQuestionMapper.selectCount(new LambdaQueryWrapper<ExamQuestion>()
                .eq(ExamQuestion::getExamId, examId)
                .eq(ExamQuestion::getQuestionId, questionId));
        if (count == null || count == 0) {
            throw new BusinessException(422, "该题不在本场考试中");
        }
        Question question = questionMapper.selectById(questionId);
        if (question == null) {
            throw new BusinessException(404, "题目不存在");
        }
        return question;
    }

    private void validate(Question question, List<String> answers) {
        QuestionType type = QuestionType.of(question.getQtype());
        if (type == null) {
            return;
        }
        List<String> values = answers == null ? List.of() : answers;
        switch (type) {
            case SINGLE -> {
                if (values.size() > 1) {
                    throw new BusinessException(422, "单选题只能选一个");
                }
            }
            case JUDGE -> {
                if (values.size() == 1) {
                    String v = String.valueOf(values.get(0)).toLowerCase();
                    if (!"true".equals(v) && !"false".equals(v)) {
                        throw new BusinessException(422, "判断题答案必须为 true 或 false");
                    }
                }
            }
            default -> {
                // 多选/填空/主观题不限制数量
            }
        }
    }

    private void markLoggedIn(Long studentId) {
        ExamStudent student = examStudentMapper.selectById(studentId);
        if (student != null && "UNBOUND".equals(student.getStatus())) {
            ExamStudent patch = new ExamStudent();
            patch.setId(studentId);
            patch.setStatus("LOGGED_IN");
            examStudentMapper.updateById(patch);
        }
    }

    private String writeContent(List<String> answers) {
        try {
            return objectMapper.writeValueAsString(answers == null ? List.of() : answers);
        } catch (Exception e) {
            throw new BusinessException(500, "答案保存失败");
        }
    }

    @SuppressWarnings("unchecked")
    private List<String> readContent(String json) {
        if (json == null || json.isBlank()) {
            return List.of();
        }
        try {
            return objectMapper.readValue(json, List.class);
        } catch (Exception e) {
            return List.of();
        }
    }
}
