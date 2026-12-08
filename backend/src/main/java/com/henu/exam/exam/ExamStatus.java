package com.henu.exam.exam;

/**
 * 考试状态机（设计文档第 4 节）：
 * DRAFT -> READY -> RUNNING -> FINISHED -> GRADING -> DONE -> ARCHIVED
 */
public enum ExamStatus {

    /** 草稿：可自由编辑 */
    DRAFT,
    /** 已就绪：可开考 */
    READY,
    /** 进行中：全局同时只能有一场 */
    RUNNING,
    /** 已结束：不再收卷 */
    FINISHED,
    /** 批阅中 */
    GRADING,
    /** 成绩已发布 */
    DONE,
    /** 已归档 */
    ARCHIVED;

    public boolean isEditable() {
        return this == DRAFT || this == READY;
    }

    public static ExamStatus of(String value) {
        if (value == null) {
            return null;
        }
        for (ExamStatus s : values()) {
            if (s.name().equalsIgnoreCase(value.trim())) {
                return s;
            }
        }
        return null;
    }
}
