package com.henu.exam.admin.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public class TeacherCreateRequest {

    @NotBlank(message = "不能为空")
    @Pattern(regexp = "^[A-Za-z0-9_]{3,20}$", message = "需为 3~20 位字母、数字或下划线")
    private String tname;

    @NotBlank(message = "不能为空")
    @Size(max = 50, message = "最长 50 个字符")
    private String tfullname;

    private boolean admin;

    public String getTname() {
        return tname;
    }

    public void setTname(String tname) {
        this.tname = tname;
    }

    public String getTfullname() {
        return tfullname;
    }

    public void setTfullname(String tfullname) {
        this.tfullname = tfullname;
    }

    public boolean isAdmin() {
        return admin;
    }

    public void setAdmin(boolean admin) {
        this.admin = admin;
    }
}
