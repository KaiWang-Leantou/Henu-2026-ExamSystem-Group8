package com.henu.exam.admin.dto;

public class PasswordResetResult {

    private Long id;
    private String tname;
    private String initialPassword;

    public PasswordResetResult() {
    }

    public PasswordResetResult(Long id, String tname, String initialPassword) {
        this.id = id;
        this.tname = tname;
        this.initialPassword = initialPassword;
    }

    public Long getId() {
        return id;
    }

    public String getTname() {
        return tname;
    }

    public String getInitialPassword() {
        return initialPassword;
    }
}
