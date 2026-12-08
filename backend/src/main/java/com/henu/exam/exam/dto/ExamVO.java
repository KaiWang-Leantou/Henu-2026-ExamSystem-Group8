package com.henu.exam.exam.dto;

import java.time.LocalDateTime;

import com.henu.exam.entity.Exam;

public class ExamVO {

    private Long id;
    private String title;
    private String mode;
    private String modeLabel;
    private String status;
    private String statusLabel;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private Integer durationMin;
    private boolean autoStart;
    private String examPass;
    private Integer studentCount;
    private LocalDateTime createdAt;

    public static ExamVO from(Exam e) {
        ExamVO vo = new ExamVO();
        vo.id = e.getId();
        vo.title = e.getTitle();
        vo.mode = e.getMode();
        vo.modeLabel = labelOfMode(e.getMode());
        vo.status = e.getStatus();
        vo.statusLabel = labelOfStatus(e.getStatus());
        vo.startTime = e.getStartTime();
        vo.endTime = e.getStartTime() == null || e.getDurationMin() == null
                ? null : e.getStartTime().plusMinutes(e.getDurationMin());
        vo.durationMin = e.getDurationMin();
        vo.autoStart = Integer.valueOf(1).equals(e.getAutoStart());
        vo.examPass = e.getExamPass();
        vo.createdAt = e.getCreatedAt();
        return vo;
    }

    public static String labelOfMode(String mode) {
        if (mode == null) {
            return "";
        }
        return switch (mode) {
            case "ONLINE" -> "在线考试";
            case "FILE" -> "文件收发";
            case "HYBRID" -> "混合模式";
            default -> mode;
        };
    }

    public static String labelOfStatus(String status) {
        if (status == null) {
            return "";
        }
        return switch (status) {
            case "DRAFT" -> "草稿";
            case "READY" -> "已就绪";
            case "RUNNING" -> "进行中";
            case "FINISHED" -> "已结束";
            case "GRADING" -> "批阅中";
            case "DONE" -> "已完成";
            case "ARCHIVED" -> "已归档";
            default -> status;
        };
    }

    public Long getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getMode() {
        return mode;
    }

    public String getModeLabel() {
        return modeLabel;
    }

    public String getStatus() {
        return status;
    }

    public String getStatusLabel() {
        return statusLabel;
    }

    public LocalDateTime getStartTime() {
        return startTime;
    }

    public LocalDateTime getEndTime() {
        return endTime;
    }

    public Integer getDurationMin() {
        return durationMin;
    }

    public boolean isAutoStart() {
        return autoStart;
    }

    public String getExamPass() {
        return examPass;
    }

    public Integer getStudentCount() {
        return studentCount;
    }

    public void setStudentCount(Integer studentCount) {
        this.studentCount = studentCount;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
