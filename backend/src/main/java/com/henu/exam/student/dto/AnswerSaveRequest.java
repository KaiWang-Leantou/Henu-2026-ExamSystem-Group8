package com.henu.exam.student.dto;

import java.util.List;

import jakarta.validation.constraints.NotNull;

public class AnswerSaveRequest {

    /** 选项 id 数组 / 填空数组 / 主观题文本数组 */
    @NotNull(message = "不能为空")
    private List<String> answers;

    public List<String> getAnswers() {
        return answers;
    }

    public void setAnswers(List<String> answers) {
        this.answers = answers;
    }
}
