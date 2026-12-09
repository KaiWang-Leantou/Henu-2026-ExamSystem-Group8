package com.henu.exam.notify;

import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.stereotype.Service;

/**
 * 业务事件的统一出口：把"发通知"和"业务逻辑"解耦，
 * 调用方只关心事件语义，不用拼 Map。
 */
@Service
public class NoticeSender {

    private final NotificationService notificationService;

    public NoticeSender(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    private Map<String, Object> payload(String message, String level, Object extra) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("message", message);
        data.put("level", level);
        data.put("time", System.currentTimeMillis());
        if (extra != null) {
            data.put("detail", extra);
        }
        return data;
    }

    /** 考试开始：通知本场所有学生 */
    public void examStarted(Long examId, String title) {
        notificationService.sendToExamStudents(examId, "exam.start",
                payload("考试「" + title + "」已开始，请立即登录作答", "success", examId));
        notificationService.sendToExamTeacher(examId, "exam.start",
                payload("考试「" + title + "」已开始", "info", examId));
    }

    /** 考试结束：通知学生与教师 */
    public void examFinished(Long examId, String title) {
        notificationService.sendToExamStudents(examId, "exam.finish",
                payload("考试「" + title + "」已结束，请停止作答", "warning", examId));
        notificationService.sendToExamTeacher(examId, "exam.finish",
                payload("考试「" + title + "」已结束", "info", examId));
    }

    /** 开考提醒（提前 N 分钟） */
    public void examRemind(Long examId, String title, long minutes) {
        notificationService.sendToExamStudents(examId, "exam.remind",
                payload("考试「" + title + "」还剩 " + minutes + " 分钟", "warning", examId));
    }

    /** 学生交卷：通知监考教师 */
    public void answerSubmitted(Long examId, String sno, String sname) {
        notificationService.sendToExamTeacher(examId, "answer.submit",
                payload(sname + "（" + sno + "）已交卷", "info", examId));
    }
}
