package com.henu.exam.question.dto;

import java.math.BigDecimal;
import java.util.List;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public class QuestionSaveRequest {

    @NotBlank(message = "不能为空")
    private String qtype;

    @NotBlank(message = "不能为空")
    private String stem;

    /** 选项文本（SINGLE/MULTIPLE 必填），系统自动分配 o1..oN */
    private List<String> options;

    /** 答案：SINGLE/MULTIPLE 为选项字母 A/B/C；JUDGE 为 true/false；FILL 为可接受答案（可含 |） */
    private List<String> answers;

    @NotNull(message = "不能为空")
    private BigDecimal score;

    private String knowledge;

    private Integer difficulty;

    public String getQtype() {
        return qtype;
    }

    public void setQtype(String qtype) {
        this.qtype = qtype;
    }

    public String getStem() {
        return stem;
    }

    public void setStem(String stem) {
        this.stem = stem;
    }

    public List<String> getOptions() {
        return options;
    }

    public void setOptions(List<String> options) {
        this.options = options;
    }

    public List<String> getAnswers() {
        return answers;
    }

    public void setAnswers(List<String> answers) {
        this.answers = answers;
    }

    public BigDecimal getScore() {
        return score;
    }

    public void setScore(BigDecimal score) {
        this.score = score;
    }

    public String getKnowledge() {
        return knowledge;
    }

    public void setKnowledge(String knowledge) {
        this.knowledge = knowledge;
    }

    public Integer getDifficulty() {
        return difficulty;
    }

    public void setDifficulty(Integer difficulty) {
        this.difficulty = difficulty;
    }
}
