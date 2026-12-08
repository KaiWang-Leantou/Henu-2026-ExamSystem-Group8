package com.henu.exam.admin.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class TeacherUpdateRequest {

    @NotBlank(message = "不能为空")
    @Size(max = 50, message = "最长 50 个字符")
    private String tfullname;

    private boolean admin;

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
