package com.henu.exam.admin.dto;

import java.time.LocalDateTime;

import com.henu.exam.entity.Teacher;

public class TeacherVO {

    private Long id;
    private String tname;
    private String tfullname;
    private boolean admin;
    private boolean mustChangePass;
    private LocalDateTime createdAt;

    public static TeacherVO from(Teacher t) {
        TeacherVO vo = new TeacherVO();
        vo.id = t.getId();
        vo.tname = t.getTname();
        vo.tfullname = t.getTfullname();
        vo.admin = Integer.valueOf(1).equals(t.getIsAdmin());
        vo.mustChangePass = Integer.valueOf(1).equals(t.getMustChangePass());
        vo.createdAt = t.getCreatedAt();
        return vo;
    }

    public Long getId() {
        return id;
    }

    public String getTname() {
        return tname;
    }

    public String getTfullname() {
        return tfullname;
    }

    public boolean isAdmin() {
        return admin;
    }

    public boolean isMustChangePass() {
        return mustChangePass;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
