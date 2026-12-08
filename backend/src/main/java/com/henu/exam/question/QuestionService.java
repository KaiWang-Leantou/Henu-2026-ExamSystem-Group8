package com.henu.exam.question;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.henu.exam.common.BusinessException;
import com.henu.exam.common.PageResult;
import com.henu.exam.entity.Question;
import com.henu.exam.mapper.QuestionMapper;
import com.henu.exam.question.dto.OptionItem;
import com.henu.exam.question.dto.QuestionSaveRequest;
import com.henu.exam.question.dto.QuestionVO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class QuestionService {

    private static final String[] LABELS = {
        "", "", "", "", "", ""
    };

    private final QuestionMapper questionMapper;
    private final ObjectMapper objectMapper;

    public QuestionService(QuestionMapper questionMapper, ObjectMapper objectMapper) {
        this.questionMapper = questionMapper;
        this.objectMapper = objectMapper;
    }

    public static String labelOf(String qtype) {
        if (qtype == null) {
            return "";
        }
        return switch (qtype) {
            case "SINGLE" -> "单选题";
            case "MULTIPLE" -> "多选题";
            case "JUDGE" -> "判断题";
            case "FILL" -> "填空题";
            case "SHORT" -> "简答题";
            case "ESSAY" -> "论述题";
            default -> qtype;
        };
    }

    public PageResult<QuestionVO> page(Long teacherId, int page, int size, String qtype,
                                       String keyword, boolean onlyBank) {
        LambdaQueryWrapper<Question> wrapper = new LambdaQueryWrapper<Question>()
                .eq(Question::getTeacherId, teacherId)
                .orderByDesc(Question::getId);
        if (onlyBank) {
            wrapper.isNull(Question::getExamId);
        }
        if (qtype != null && !qtype.isBlank()) {
            wrapper.eq(Question::getQtype, qtype.trim().toUpperCase());
        }
        if (keyword != null && !keyword.isBlank()) {
            wrapper.like(Question::getStem, keyword.trim());
        }
        Page<Question> result = questionMapper.selectPage(
                new Page<>(Math.max(page, 1), Math.min(Math.max(size, 1), 200)), wrapper);
        return PageResult.of(result.getTotal(),
                result.getRecords().stream().map(this::toVO).toList());
    }

    public QuestionVO get(Long id, Long teacherId) {
        return toVO(requireOwned(id, teacherId));
    }

    public Question requireOwned(Long id, Long teacherId) {
        Question q = questionMapper.selectById(id);
        if (q == null) {
            throw new BusinessException(404, "题目不存在");
        }
        if (!q.getTeacherId().equals(teacherId)) {
            throw new BusinessException(403, "无权操作该题目");
        }
        return q;
    }

    @Transactional
    public QuestionVO create(Long teacherId, QuestionSaveRequest request, Long examId) {
        Question q = new Question();
        q.setTeacherId(teacherId);
        q.setExamId(examId);
        apply(q, request);
        q.setCreatedAt(LocalDateTime.now());
        questionMapper.insert(q);
        return toVO(q);
    }

    @Transactional
    public QuestionVO update(Long id, Long teacherId, QuestionSaveRequest request) {
        Question q = requireOwned(id, teacherId);
        apply(q, request);
        questionMapper.updateById(q);
        return toVO(q);
    }

    @Transactional
    public void delete(Long id, Long teacherId) {
        requireOwned(id, teacherId);
        questionMapper.deleteById(id);
    }

    private void apply(Question q, QuestionSaveRequest request) {
        QuestionType type = QuestionType.of(request.getQtype());
        if (type == null) {
            throw new BusinessException(422, "未知题型: " + request.getQtype());
        }
        if (request.getScore() == null || request.getScore().signum() <= 0) {
            throw new BusinessException(422, "分值必须大于 0");
        }

        List<OptionItem> options = new ArrayList<>();
        List<String> answers = new ArrayList<>();

        switch (type) {
            case SINGLE, MULTIPLE -> {
                List<String> texts = request.getOptions();
                if (texts == null || texts.size() < 2) {
                    throw new BusinessException(422, "选择题至少需要 2 个选项");
                }
                for (int i = 0; i < texts.size(); i++) {
                    String text = texts.get(i);
                    if (text == null || text.isBlank()) {
                        throw new BusinessException(422, "第 " + (i + 1) + " 个选项为空");
                    }
                    options.add(new OptionItem(optionId(i), text.trim()));
                }
                List<String> keys = normalizeAnswers(request.getAnswers(), options.size());
                if (keys.isEmpty()) {
                    throw new BusinessException(422, "请设置正确答案");
                }
                if (type == QuestionType.SINGLE && keys.size() != 1) {
                    throw new BusinessException(422, "单选题只能有一个正确答案");
                }
                answers.addAll(keys);
            }
            case JUDGE -> {
                String v = request.getAnswers() == null || request.getAnswers().isEmpty()
                        ? "" : request.getAnswers().get(0).trim().toLowerCase();
                if (!"true".equals(v) && !"false".equals(v)) {
                    throw new BusinessException(422, "判断题答案必须为 true 或 false");
                }
                answers.add(v);
            }
            case FILL -> {
                String v = request.getAnswers() == null || request.getAnswers().isEmpty()
                        ? "" : String.join("|", request.getAnswers()).trim();
                if (v.isEmpty()) {
                    throw new BusinessException(422, "请设置填空答案");
                }
                answers.add(v);
            }
            case SHORT, ESSAY -> {
                // 主观题无标准答案
            }
        }

        q.setQtype(type.name());
        q.setStem(request.getStem().trim());
        q.setScore(request.getScore());
        q.setKnowledge(request.getKnowledge());
        q.setDifficulty(request.getDifficulty());
        q.setOptionsJson(options.isEmpty() ? null : writeJson(options));
        q.setAnswerJson(answers.isEmpty() ? null : writeJson(answers));
    }

    /** 选项字母 A/B/C...；也接受 o1/lowercase 形式 */
    private List<String> normalizeAnswers(List<String> raw, int optionCount) {
        List<String> result = new ArrayList<>();
        if (raw == null) {
            return result;
        }
        for (String item : raw) {
            if (item == null || item.isBlank()) {
                continue;
            }
            String v = item.trim().toUpperCase();
            if (v.startsWith("O") && v.length() > 1) {
                v = v.substring(1);
            }
            if (v.length() != 1) {
                continue;
            }
            int idx = v.charAt(0) - 'A';
            if (idx >= 0 && idx < optionCount) {
                String id = optionId(idx);
                if (!result.contains(id)) {
                    result.add(id);
                }
            }
        }
        return result;
    }

    public static String optionId(int index) {
        return "o" + (index + 1);
    }

    public String writeJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (Exception e) {
            throw new BusinessException(500, "题目序列化失败");
        }
    }

    public List<OptionItem> readOptions(String json) {
        if (json == null || json.isBlank()) {
            return List.of();
        }
        try {
            return objectMapper.readValue(json, new TypeReference<List<OptionItem>>() {
            });
        } catch (Exception e) {
            return List.of();
        }
    }

    public List<String> readAnswers(String json) {
        if (json == null || json.isBlank()) {
            return List.of();
        }
        try {
            return objectMapper.readValue(json, new TypeReference<List<String>>() {
            });
        } catch (Exception e) {
            return List.of();
        }
    }

    public QuestionVO toVO(Question q) {
        QuestionVO vo = new QuestionVO();
        vo.setId(q.getId());
        vo.setQtype(q.getQtype());
        vo.setTypeLabel(labelOf(q.getQtype()));
        vo.setStem(q.getStem());
        vo.setOptions(readOptions(q.getOptionsJson()));
        vo.setAnswers(readAnswers(q.getAnswerJson()));
        vo.setScore(q.getScore());
        vo.setKnowledge(q.getKnowledge());
        vo.setDifficulty(q.getDifficulty());
        vo.setExamId(q.getExamId());
        vo.setCreatedAt(q.getCreatedAt());
        return vo;
    }
}
