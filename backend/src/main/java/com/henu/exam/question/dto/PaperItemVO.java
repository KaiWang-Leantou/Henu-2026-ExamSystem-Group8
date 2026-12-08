package com.henu.exam.question.dto;

import java.math.BigDecimal;

public class PaperItemVO {

    /** exam_question.id */
    private Long itemId;
    private Long questionId;
    private String qtype;
    private String typeLabel;
    private String stem;
    private java.util.List<OptionItem> options;
    private java.util.List<String> answers;
    private BigDecimal score;
    private Integer sortOrder;
    private String knowledge;

    public Long getItemId() {
        return itemId;
    }

    public void setItemId(Long itemId) {
        this.itemId = itemId;
    }

    public Long getQuestionId() {
        return questionId;
    }

    public void setQuestionId(Long questionId) {
        this.questionId = questionId;
    }

    public String getQtype() {
        return qtype;
    }

    public void setQtype(String qtype) {
        this.qtype = qtype;
    }

    public String getTypeLabel() {
        return typeLabel;
    }

    public void setTypeLabel(String typeLabel) {
        this.typeLabel = typeLabel;
    }

    public String getStem() {
        return stem;
    }

    public void setStem(String stem) {
        this.stem = stem;
    }

    public java.util.List<OptionItem> getOptions() {
        return options;
    }

    public void setOptions(java.util.List<OptionItem> options) {
        this.options = options;
    }

    public java.util.List<String> getAnswers() {
        return answers;
    }

    public void setAnswers(java.util.List<String> answers) {
        this.answers = answers;
    }

    public BigDecimal getScore() {
        return score;
    }

    public void setScore(BigDecimal score) {
        this.score = score;
    }

    public Integer getSortOrder() {
        return sortOrder;
    }

    public void setSortOrder(Integer sortOrder) {
        this.sortOrder = sortOrder;
    }

    public String getKnowledge() {
        return knowledge;
    }

    public void setKnowledge(String knowledge) {
        this.knowledge = knowledge;
    }
}
