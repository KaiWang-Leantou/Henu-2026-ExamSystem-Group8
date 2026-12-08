package com.henu.exam.exam.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class StudentAddRequest {

    @NotBlank(message = "不能为空")
    @Size(max = 50, message = "最长 50 个字符")
    private String sno;

    @NotBlank(message = "不能为空")
    @Size(max = 50, message = "最长 50 个字符")
    private String sname;

    private String sclass;

    private String seatNo;

    public String getSno() {
        return sno;
    }

    public void setSno(String sno) {
        this.sno = sno;
    }

    public String getSname() {
        return sname;
    }

    public void setSname(String sname) {
        this.sname = sname;
    }

    public String getSclass() {
        return sclass;
    }

    public void setSclass(String sclass) {
        this.sclass = sclass;
    }

    public String getSeatNo() {
        return seatNo;
    }

    public void setSeatNo(String seatNo) {
        this.seatNo = seatNo;
    }
}
