package com.henu.exam.auth.dto;

import jakarta.validation.constraints.NotBlank;

public class LoginRequest {

    /** admin | teacher | student（大小写不敏感） */
    @NotBlank(message = "不能为空")
    private String role;

    /** 管理员/教师为登录名，学生为学号 */
    @NotBlank(message = "不能为空")
    private String name;

    /** 管理员/教师口令；学生为姓名 */
    private String password;

    /** 学生专用：考场口令 */
    private String examPass;

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public String getExamPass() {
        return examPass;
    }

    public void setExamPass(String examPass) {
        this.examPass = examPass;
    }
}
