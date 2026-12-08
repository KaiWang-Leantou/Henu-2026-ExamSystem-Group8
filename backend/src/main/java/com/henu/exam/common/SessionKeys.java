package com.henu.exam.common;

/**
 * 会话属性名统一在此定义，避免各处硬编码字符串。
 */
public final class SessionKeys {

    /** 角色：ADMIN / TEACHER / STUDENT */
    public static final String ROLE = "role";
    /** 用户主键（学生为 exam_student.id） */
    public static final String USER_ID = "userId";
    /** 登录名 */
    public static final String USER_NAME = "userName";
    /** 显示名 */
    public static final String FULL_NAME = "fullName";
    /** 学生专用：当前考试 id */
    public static final String EXAM_ID = "examId";
    /** 学生登录时绑定的 IP */
    public static final String BOUND_IP = "boundIp";

    /** 是否需要强制修改口令 */
    public static final String MUST_CHANGE_PASS = "mustChangePass";

    private SessionKeys() {
    }
}
