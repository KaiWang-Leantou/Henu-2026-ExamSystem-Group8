package com.henu.exam.exam.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import com.henu.exam.entity.ExamStudent;

public class ExamStudentVO {

    private Long id;
    private String sno;
    private String sname;
    private String sclass;
    private String seatNo;
    private String status;
    private BigDecimal totalScore;
    private LocalDateTime submittedAt;

    public static ExamStudentVO from(ExamStudent s) {
        ExamStudentVO vo = new ExamStudentVO();
        vo.id = s.getId();
        vo.sno = s.getSno();
        vo.sname = s.getSname();
        vo.sclass = s.getSclass();
        vo.seatNo = s.getSeatNo();
        vo.status = s.getStatus();
        vo.totalScore = s.getTotalScore();
        vo.submittedAt = s.getSubmittedAt();
        return vo;
    }

    public Long getId() {
        return id;
    }

    public String getSno() {
        return sno;
    }

    public String getSname() {
        return sname;
    }

    public String getSclass() {
        return sclass;
    }

    public String getSeatNo() {
        return seatNo;
    }

    public String getStatus() {
        return status;
    }

    public BigDecimal getTotalScore() {
        return totalScore;
    }

    public LocalDateTime getSubmittedAt() {
        return submittedAt;
    }
}
