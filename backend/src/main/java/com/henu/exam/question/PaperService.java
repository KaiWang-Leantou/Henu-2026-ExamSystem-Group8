package com.henu.exam.question;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.henu.exam.common.BusinessException;
import com.henu.exam.entity.Exam;
import com.henu.exam.entity.ExamQuestion;
import com.henu.exam.entity.Question;
import com.henu.exam.exam.ExamService;
import com.henu.exam.exam.ExamStatus;
import com.henu.exam.mapper.ExamQuestionMapper;
import com.henu.exam.mapper.QuestionMapper;
import com.henu.exam.question.dto.PaperItemVO;
import com.henu.exam.question.dto.QuestionSaveRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PaperService {

    private final ExamQuestionMapper examQuestionMapper;
    private final QuestionMapper questionMapper;
    private final QuestionService questionService;
    private final ExamService examService;

    public PaperService(ExamQuestionMapper examQuestionMapper, QuestionMapper questionMapper,
                        QuestionService questionService, ExamService examService) {
        this.examQuestionMapper = examQuestionMapper;
        this.questionMapper = questionMapper;
        this.questionService = questionService;
        this.examService = examService;
    }

    public List<PaperItemVO> list(Long examId, Long teacherId, boolean admin) {
        examService.getOwned(examId, teacherId, admin);
        List<ExamQuestion> items = examQuestionMapper.selectList(
                new LambdaQueryWrapper<ExamQuestion>()
                        .eq(ExamQuestion::getExamId, examId)
                        .orderByAsc(ExamQuestion::getSortOrder)
                        .orderByAsc(ExamQuestion::getId));
        if (items.isEmpty()) {
            return List.of();
        }
        Map<Long, Question> questions = questionMapper.selectBatchIds(
                        items.stream().map(ExamQuestion::getQuestionId).toList())
                .stream().collect(Collectors.toMap(Question::getId, Function.identity()));

        List<PaperItemVO> result = new ArrayList<>();
        for (ExamQuestion item : items) {
            Question q = questions.get(item.getQuestionId());
            if (q == null) {
                continue;
            }
            PaperItemVO vo = new PaperItemVO();
            vo.setItemId(item.getId());
            vo.setQuestionId(q.getId());
            vo.setQtype(q.getQtype());
            vo.setTypeLabel(QuestionService.labelOf(q.getQtype()));
            vo.setStem(q.getStem());
            vo.setOptions(questionService.readOptions(q.getOptionsJson()));
            vo.setAnswers(questionService.readAnswers(q.getAnswerJson()));
            vo.setScore(item.getScore());
            vo.setSortOrder(item.getSortOrder());
            vo.setKnowledge(q.getKnowledge());
            result.add(vo);
        }
        return result;
    }

    @Transactional
    public void addFromBank(Long examId, Long teacherId, boolean admin, Long questionId) {
        Exam exam = requireEditable(examId, teacherId, admin);
        Question q = questionService.requireOwned(questionId, teacherId);
        if (q.getExamId() != null && !q.getExamId().equals(examId)) {
            throw new BusinessException(422, "该题目属于其他考试，不能加入本卷");
        }
        Long exists = examQuestionMapper.selectCount(new LambdaQueryWrapper<ExamQuestion>()
                .eq(ExamQuestion::getExamId, examId)
                .eq(ExamQuestion::getQuestionId, questionId));
        if (exists != null && exists > 0) {
            throw new BusinessException(409, "该题已在试卷中");
        }
        ExamQuestion item = new ExamQuestion();
        item.setExamId(examId);
        item.setQuestionId(questionId);
        item.setScore(q.getScore() == null ? BigDecimal.ONE : q.getScore());
        item.setSortOrder(nextSortOrder(examId));
        item.setShuffleOptions(0);
        examQuestionMapper.insert(item);
    }

    @Transactional
    public Long createAndAdd(Long examId, Long teacherId, boolean admin, QuestionSaveRequest request) {
        Exam exam = requireEditable(examId, teacherId, admin);
        var vo = questionService.create(teacherId, request, exam.getId());
        ExamQuestion item = new ExamQuestion();
        item.setExamId(examId);
        item.setQuestionId(vo.getId());
        item.setScore(request.getScore());
        item.setSortOrder(nextSortOrder(examId));
        item.setShuffleOptions(0);
        examQuestionMapper.insert(item);
        return item.getId();
    }

    @Transactional
    public void updateItem(Long examId, Long itemId, Long teacherId, boolean admin,
                           BigDecimal score, Integer sortOrder) {
        requireEditable(examId, teacherId, admin);
        ExamQuestion item = requireItem(examId, itemId);
        if (score != null) {
            if (score.signum() <= 0) {
                throw new BusinessException(422, "分值必须大于 0");
            }
            item.setScore(score);
        }
        if (sortOrder != null) {
            item.setSortOrder(sortOrder);
        }
        examQuestionMapper.updateById(item);
    }

    @Transactional
    public void removeItem(Long examId, Long itemId, Long teacherId, boolean admin) {
        requireEditable(examId, teacherId, admin);
        ExamQuestion item = requireItem(examId, itemId);
        examQuestionMapper.deleteById(item.getId());
        // 试卷专属题一并删除，避免残留
        Question q = questionMapper.selectById(item.getQuestionId());
        if (q != null && examId.equals(q.getExamId())) {
            questionMapper.deleteById(q.getId());
        }
    }

    @Transactional
    public void move(Long examId, Long itemId, Long teacherId, boolean admin, String direction) {
        requireEditable(examId, teacherId, admin);
        List<ExamQuestion> items = examQuestionMapper.selectList(
                new LambdaQueryWrapper<ExamQuestion>()
                        .eq(ExamQuestion::getExamId, examId)
                        .orderByAsc(ExamQuestion::getSortOrder)
                        .orderByAsc(ExamQuestion::getId));
        int index = -1;
        for (int i = 0; i < items.size(); i++) {
            if (items.get(i).getId().equals(itemId)) {
                index = i;
                break;
            }
        }
        if (index < 0) {
            throw new BusinessException(404, "试卷题目不存在");
        }
        int target = "up".equalsIgnoreCase(direction) ? index - 1 : index + 1;
        if (target < 0 || target >= items.size()) {
            return;
        }
        ExamQuestion current = items.get(index);
        ExamQuestion other = items.get(target);
        Integer currentOrder = current.getSortOrder();
        current.setSortOrder(other.getSortOrder());
        other.setSortOrder(currentOrder);
        examQuestionMapper.updateById(current);
        examQuestionMapper.updateById(other);
    }

    public BigDecimal totalScore(Long examId) {
        List<ExamQuestion> items = examQuestionMapper.selectList(
                new LambdaQueryWrapper<ExamQuestion>().eq(ExamQuestion::getExamId, examId));
        BigDecimal total = BigDecimal.ZERO;
        for (ExamQuestion item : items) {
            total = total.add(item.getScore() == null ? BigDecimal.ZERO : item.getScore());
        }
        return total;
    }

    public long count(Long examId) {
        Long n = examQuestionMapper.selectCount(new LambdaQueryWrapper<ExamQuestion>()
                .eq(ExamQuestion::getExamId, examId));
        return n == null ? 0 : n;
    }

    private Exam requireEditable(Long examId, Long teacherId, boolean admin) {
        Exam exam = examService.getOwned(examId, teacherId, admin);
        if (!ExamStatus.of(exam.getStatus()).isEditable()) {
            throw new BusinessException(409, "考试已开始，不能修改试卷");
        }
        return exam;
    }

    private ExamQuestion requireItem(Long examId, Long itemId) {
        ExamQuestion item = examQuestionMapper.selectById(itemId);
        if (item == null || !item.getExamId().equals(examId)) {
            throw new BusinessException(404, "试卷题目不存在");
        }
        return item;
    }

    private int nextSortOrder(Long examId) {
        List<ExamQuestion> items = examQuestionMapper.selectList(
                new LambdaQueryWrapper<ExamQuestion>()
                        .eq(ExamQuestion::getExamId, examId)
                        .orderByDesc(ExamQuestion::getSortOrder)
                        .last("limit 1"));
        if (items.isEmpty() || items.get(0).getSortOrder() == null) {
            return 10;
        }
        return items.get(0).getSortOrder() + 10;
    }
}
