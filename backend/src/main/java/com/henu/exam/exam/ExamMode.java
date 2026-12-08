package com.henu.exam.exam;

/**
 * 三种考试模式（设计文档 3.1）。
 */
public enum ExamMode {

    /** 在线组卷 + 在线作答 + 客观题自动判分 */
    ONLINE,
    /** 上传试卷文件 + 上传答案文件 + 全人工 */
    FILE,
    /** 在线题 + 试卷附件 + 客观自动/主观人工 */
    HYBRID;

    public static ExamMode of(String value) {
        if (value == null) {
            return null;
        }
        for (ExamMode m : values()) {
            if (m.name().equalsIgnoreCase(value.trim())) {
                return m;
            }
        }
        return null;
    }
}
