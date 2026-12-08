package com.henu.exam.question.dto;

import jakarta.validation.constraints.NotNull;

public class PaperAddRequest {

    @NotNull(message = "不能为空")
    private Long questionId;

    public Long getQuestionId() {
        return questionId;
    }

    public void setQuestionId(Long questionId) {
        this.questionId = questionId;
    }
}
