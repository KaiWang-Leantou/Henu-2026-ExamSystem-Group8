package com.henu.exam.student;

import java.time.LocalDateTime;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.henu.exam.admin.AdminConfigService;
import com.henu.exam.auth.dto.LoginResponse;
import com.henu.exam.common.BusinessException;
import com.henu.exam.common.IpUtils;
import com.henu.exam.common.Roles;
import com.henu.exam.common.SessionKeys;
import com.henu.exam.entity.Binding;
import com.henu.exam.entity.Exam;
import com.henu.exam.entity.ExamStudent;
import com.henu.exam.exam.ExamStatus;
import com.henu.exam.mapper.BindingMapper;
import com.henu.exam.mapper.ExamMapper;
import com.henu.exam.mapper.ExamStudentMapper;
import com.henu.exam.student.dto.StudentLoginRequest;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

/**
 * 学生登录 + IP 严格绑定（设计决策 D5/D6，保留旧系统语义）。
 *
 * 规则：
 * 1. 一场考试内，一个学号只能绑定一个 IP；
 * 2. 一场考试内，一个 IP 只能绑定一个学号；
 * 3. 换机器必须由教师解锁；
 * 4. 开关关闭或 record-only 时只记录不拦截。
 *
 * 另外：如果当前没有进行中的考试，允许学生以"只读"方式登录自己最近参加过的考试，
 * 用于查看成绩（此时不做 IP 绑定）。
 */
@Service
public class StudentLoginService {

    private static final Logger log = LoggerFactory.getLogger(StudentLoginService.class);

    private final ExamMapper examMapper;
    private final ExamStudentMapper examStudentMapper;
    private final BindingMapper bindingMapper;
    private final AdminConfigService configService;

    public StudentLoginService(ExamMapper examMapper, ExamStudentMapper examStudentMapper,
                               BindingMapper bindingMapper, AdminConfigService configService) {
        this.examMapper = examMapper;
        this.examStudentMapper = examStudentMapper;
        this.bindingMapper = bindingMapper;
        this.configService = configService;
    }

    public LoginResponse login(StudentLoginRequest request, HttpServletRequest httpRequest) {
        String sno = request.getName().trim();
        String sname = request.getPassword() == null ? "" : request.getPassword().trim();
        if (sname.isEmpty()) {
            throw new BusinessException(422, "请输入姓名");
        }

        Exam running = currentRunningExam();
        Exam exam;
        ExamStudent student;
        if (running != null) {
            exam = running;
            if (exam.getExamPass() != null && !exam.getExamPass().isBlank()
                    && !exam.getExamPass().equals(request.getExamPass())) {
                throw new BusinessException(403, "考场口令不正确");
            }
            student = findStudent(exam.getId(), sno, sname);
            if (student == null) {
                throw new BusinessException(401, "学号或姓名不正确");
            }
            bindIp(exam, student, httpRequest);
        } else {
            // 没有进行中的考试：允许查看最近参加过的考试（只读，不绑定 IP）
            student = latestStudent(sno, sname);
            if (student == null) {
                throw new BusinessException(422, "当前没有进行中的考试");
            }
            exam = examMapper.selectById(student.getExamId());
            if (exam == null) {
                throw new BusinessException(422, "当前没有进行中的考试");
            }
            log.info("学生只读登录（无进行中考试）: sno={}, exam={}, status={}",
                    sno, exam.getId(), exam.getStatus());
        }

        writeSession(httpRequest, exam, student, IpUtils.getClientIp(httpRequest));
        return new LoginResponse(Roles.STUDENT, student.getId(), student.getSno(),
                student.getSname(), false);
    }

    private void bindIp(Exam exam, ExamStudent student, HttpServletRequest httpRequest) {
        String ip = IpUtils.getClientIp(httpRequest);
        if (ip == null || ip.isBlank()) {
            throw new BusinessException(403, "无法识别客户端 IP，请检查网络");
        }
        boolean enabled = configService.ipBindingEnabled();
        boolean strict = !"record-only".equalsIgnoreCase(configService.ipBindingMode());
        if (enabled) {
            enforceBinding(exam.getId(), student, ip, strict, httpRequest);
        } else {
            log.info("IP 绑定已关闭，仅记录: exam={}, sno={}, ip={}",
                    exam.getId(), student.getSno(), ip);
        }
    }

    private ExamStudent findStudent(Long examId, String sno, String sname) {
        return examStudentMapper.selectOne(new LambdaQueryWrapper<ExamStudent>()
                .eq(ExamStudent::getExamId, examId)
                .eq(ExamStudent::getSno, sno)
                .eq(ExamStudent::getSname, sname)
                .last("limit 1"));
    }

    private ExamStudent latestStudent(String sno, String sname) {
        return examStudentMapper.selectOne(new LambdaQueryWrapper<ExamStudent>()
                .eq(ExamStudent::getSno, sno)
                .eq(ExamStudent::getSname, sname)
                .orderByDesc(ExamStudent::getExamId)
                .last("limit 1"));
    }

    private void enforceBinding(Long examId, ExamStudent student, String ip, boolean strict,
                                HttpServletRequest httpRequest) {
        Binding mine = bindingMapper.selectOne(new LambdaQueryWrapper<Binding>()
                .eq(Binding::getExamId, examId)
                .eq(Binding::getStudentId, student.getId())
                .last("limit 1"));

        if (mine != null) {
            if (!ip.equals(mine.getIp())) {
                if (strict) {
                    throw new BusinessException(403,
                            "该学号已在 IP " + mine.getIp() + " 登录，如需换机请联系监考教师解锁");
                }
                log.warn("学号换 IP（record-only）: sno={}, old={}, new={}",
                        student.getSno(), mine.getIp(), ip);
            }
            Binding patch = new Binding();
            patch.setId(mine.getId());
            patch.setLastAt(LocalDateTime.now());
            patch.setUserAgent(userAgent(httpRequest));
            bindingMapper.updateById(patch);
            return;
        }

        Binding byIp = bindingMapper.selectOne(new LambdaQueryWrapper<Binding>()
                .eq(Binding::getExamId, examId)
                .eq(Binding::getIp, ip)
                .last("limit 1"));
        if (byIp != null && !byIp.getStudentId().equals(student.getId())) {
            if (strict) {
                throw new BusinessException(403, "本机已登录其他学号，一台机器只能登录一个学号");
            }
            log.warn("同 IP 多学号（record-only，不建绑定）: ip={}, sno={}", ip, student.getSno());
            return;
        }

        Binding binding = new Binding();
        binding.setExamId(examId);
        binding.setStudentId(student.getId());
        binding.setIp(ip);
        binding.setUserAgent(userAgent(httpRequest));
        binding.setFirstAt(LocalDateTime.now());
        binding.setLastAt(LocalDateTime.now());
        try {
            bindingMapper.insert(binding);
        } catch (DuplicateKeyException e) {
            Binding again = bindingMapper.selectOne(new LambdaQueryWrapper<Binding>()
                    .eq(Binding::getExamId, examId)
                    .eq(Binding::getIp, ip)
                    .last("limit 1"));
            if (again != null && !again.getStudentId().equals(student.getId())) {
                throw new BusinessException(403, "本机已登录其他学号，一台机器只能登录一个学号");
            }
            throw new BusinessException(409, "登录冲突，请刷新后重试或联系监考教师");
        }
    }

    private void writeSession(HttpServletRequest request, Exam exam, ExamStudent student, String ip) {
        HttpSession session = request.getSession(true);
        session.setAttribute(SessionKeys.ROLE, Roles.STUDENT);
        session.setAttribute(SessionKeys.USER_ID, student.getId());
        session.setAttribute(SessionKeys.USER_NAME, student.getSno());
        session.setAttribute(SessionKeys.FULL_NAME, student.getSname());
        session.setAttribute(SessionKeys.EXAM_ID, exam.getId());
        session.setAttribute(SessionKeys.BOUND_IP, ip);
        session.setMaxInactiveInterval(4 * 60 * 60);
    }

    private String userAgent(HttpServletRequest request) {
        String ua = request.getHeader("User-Agent");
        return ua == null ? null : ua.substring(0, Math.min(ua.length(), 250));
    }

    public Exam currentRunningExam() {
        return examMapper.selectOne(new LambdaQueryWrapper<Exam>()
                .eq(Exam::getStatus, ExamStatus.RUNNING.name())
                .orderByDesc(Exam::getId)
                .last("limit 1"));
    }
}
