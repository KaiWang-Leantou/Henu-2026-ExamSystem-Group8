package com.henu.exam.notify;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArraySet;
import java.util.concurrent.atomic.AtomicLong;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.henu.exam.entity.Exam;
import com.henu.exam.entity.ExamStudent;
import com.henu.exam.mapper.ExamMapper;
import com.henu.exam.mapper.ExamStudentMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

/**
 * SSE 实时通知：内存中的连接表，按 "角色:用户ID" 分组。
 *
 * 设计取舍：
 *  - 不落库：课程项目单机部署，掉线后重连即可，不做离线消息队列；
 *  - 心跳：每 20 秒发一个注释行，避免 Nginx/浏览器 60 秒超时断流；
 *  - 学生用 exam_student.id 作为用户 ID（与登录会话一致）。
 */
@Service
public class NotificationService {

    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);

    /** 连接超时：30 分钟，前端会自动重连 */
    private static final long TIMEOUT_MS = 30 * 60 * 1000L;

    private final Map<String, Set<SseEmitter>> connections = new ConcurrentHashMap<>();
    private final AtomicLong seq = new AtomicLong(0);
    private final ExamMapper examMapper;
    private final ExamStudentMapper examStudentMapper;

    public NotificationService(ExamMapper examMapper, ExamStudentMapper examStudentMapper) {
        this.examMapper = examMapper;
        this.examStudentMapper = examStudentMapper;
    }

    private String key(String role, Long userId) {
        return role + ":" + userId;
    }

    public SseEmitter subscribe(String role, Long userId, String fullName) {
        SseEmitter emitter = new SseEmitter(TIMEOUT_MS);
        String key = key(role, userId);
        connections.computeIfAbsent(key, k -> new CopyOnWriteArraySet<>()).add(emitter);
        log.debug("SSE 连接建立: {} ({})，当前连接数 {}", key, fullName, count());

        emitter.onCompletion(() -> remove(key, emitter));
        emitter.onTimeout(() -> remove(key, emitter));
        emitter.onError(e -> remove(key, emitter));

        try {
            emitter.send(SseEmitter.event()
                    .id(String.valueOf(seq.incrementAndGet()))
                    .name("connected")
                    .data(Map.of("message", "已连接", "role", role)));
        } catch (IOException e) {
            remove(key, emitter);
        }
        return emitter;
    }

    private void remove(String key, SseEmitter emitter) {
        Set<SseEmitter> set = connections.get(key);
        if (set != null) {
            set.remove(emitter);
            if (set.isEmpty()) {
                connections.remove(key);
            }
        }
    }

    /** 发给某个具体用户 */
    public void sendToUser(String role, Long userId, String event, Object data) {
        Set<SseEmitter> set = connections.get(key(role, userId));
        if (set == null || set.isEmpty()) {
            return;
        }
        for (SseEmitter emitter : set) {
            try {
                emitter.send(SseEmitter.event()
                        .id(String.valueOf(seq.incrementAndGet()))
                        .name(event)
                        .data(data));
            } catch (Exception e) {
                remove(key(role, userId), emitter);
            }
        }
    }

    /** 发给某角色的所有在线用户 */
    public void broadcastRole(String role, String event, Object data) {
        for (Map.Entry<String, Set<SseEmitter>> entry : connections.entrySet()) {
            if (!entry.getKey().startsWith(role + ":")) {
                continue;
            }
            for (SseEmitter emitter : entry.getValue()) {
                try {
                    emitter.send(SseEmitter.event()
                            .id(String.valueOf(seq.incrementAndGet()))
                            .name(event)
                            .data(data));
                } catch (Exception e) {
                    remove(entry.getKey(), emitter);
                }
            }
        }
    }

    /** 发给某场考试的所有在线学生 */
    public void sendToExamStudents(Long examId, String event, Object data) {
        List<ExamStudent> students = examStudentMapper.selectList(
                new LambdaQueryWrapper<ExamStudent>().eq(ExamStudent::getExamId, examId));
        for (ExamStudent student : students) {
            sendToUser("STUDENT", student.getId(), event, data);
        }
    }

    /** 发给考试所属教师（管理员也能收到） */
    public void sendToExamTeacher(Long examId, String event, Object data) {
        Exam exam = examMapper.selectById(examId);
        if (exam == null) {
            return;
        }
        sendToUser("TEACHER", exam.getTeacherId(), event, data);
        broadcastRole("ADMIN", event, data);
    }

    /** 心跳，防止连接被中间层掐断 */
    @Scheduled(fixedDelay = 20000)
    public void heartbeat() {
        for (Map.Entry<String, Set<SseEmitter>> entry : connections.entrySet()) {
            for (SseEmitter emitter : entry.getValue()) {
                try {
                    emitter.send(SseEmitter.event().comment("ping"));
                } catch (Exception e) {
                    remove(entry.getKey(), emitter);
                }
            }
        }
    }

    public int count() {
        return connections.values().stream().mapToInt(Set::size).sum();
    }
}
