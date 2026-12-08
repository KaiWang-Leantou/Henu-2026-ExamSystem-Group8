package com.henu.exam.auth.dto;

public class LoginResponse {

    private String role;
    private Long id;
    private String name;
    private String fullName;
    private boolean mustChangePass;

    public LoginResponse() {
    }

    public LoginResponse(String role, Long id, String name, String fullName, boolean mustChangePass) {
        this.role = role;
        this.id = id;
        this.name = name;
        this.fullName = fullName;
        this.mustChangePass = mustChangePass;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public boolean isMustChangePass() {
        return mustChangePass;
    }

    public void setMustChangePass(boolean mustChangePass) {
        this.mustChangePass = mustChangePass;
    }
}
