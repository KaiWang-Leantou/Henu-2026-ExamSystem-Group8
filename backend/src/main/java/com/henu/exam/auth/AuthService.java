package com.henu.exam.auth;

import java.time.LocalDateTime;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.henu.exam.auth.dto.ChangePasswordRequest;
import com.henu.exam.auth.dto.LoginRequest;
import com.henu.exam.auth.dto.LoginResponse;
import com.henu.exam.common.BusinessException;
import com.henu.exam.common.Roles;
import com.henu.exam.common.SessionKeys;
import com.henu.exam.entity.Teacher;
import com.henu.exam.mapper.TeacherMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthService.class);

    private final TeacherMapper teacherMapper;
    private final PasswordService passwordService;
    private final com.henu.exam.student.StudentLoginService studentLoginService;

    public AuthService(TeacherMapper teacherMapper, PasswordService passwordService,
                       com.henu.exam.student.StudentLoginService studentLoginService) {
        this.teacherMapper = teacherMapper;
        this.passwordService = passwordService;
        this.studentLoginService = studentLoginService;
    }

    /** 学生登录：交给 StudentLoginService（含 IP 绑定校验）。 */
    private LoginResponse loginStudent(LoginRequest request, HttpServletRequest httpRequest) {
        com.henu.exam.student.dto.StudentLoginRequest studentRequest =
                new com.henu.exam.student.dto.StudentLoginRequest();
        studentRequest.setName(request.getName());
        studentRequest.setPassword(request.getPassword());
        studentRequest.setExamPass(request.getExamPass());
        return studentLoginService.login(studentRequest, httpRequest);
    }

    public LoginResponse login(LoginRequest request, HttpServletRequest httpRequest) {
        String role = request.getRole() == null ? "" : request.getRole().trim().toUpperCase();
        LoginResponse result;
        switch (role) {
            case Roles.ADMIN:
                result = loginTeacher(request, true, httpRequest);
                break;
            case Roles.TEACHER:
                result = loginTeacher(request, false, httpRequest);
                break;
            case Roles.STUDENT:
                result = loginStudent(request, httpRequest);
                break;
            default:
                throw new BusinessException(422, "未知的登录角色: " + request.getRole());
        }
        return result;
    }

    private LoginResponse loginTeacher(LoginRequest request, boolean requireAdmin, HttpServletRequest httpRequest) {
        String name = request.getName().trim();
        String raw = request.getPassword();
        if (raw == null || raw.isBlank()) {
            throw new BusinessException(422, "请输入口令");
        }

        Teacher teacher = teacherMapper.selectOne(new LambdaQueryWrapper<Teacher>()
                .eq(Teacher::getTname, name)
                .isNull(Teacher::getDeletedAt));

        if (teacher == null) {
            // 内置管理员：库中不存在任何管理员时，允许 admin/admin
            if (requireAdmin && "admin".equals(name) && "admin".equals(raw)
                    && teacherMapper.selectCount(new LambdaQueryWrapper<Teacher>()
                        .eq(Teacher::getIsAdmin, 1)) == 0) {
                writeSession(httpRequest, Roles.ADMIN, 0L, "admin", "内置管理员", true);
                log.info("使用内置管理员登录");
                return new LoginResponse(Roles.ADMIN, 0L, "admin", "内置管理员", true);
            }
            throw new BusinessException(401, "账号或口令错误");
        }

        if (requireAdmin && !Integer.valueOf(1).equals(teacher.getIsAdmin())) {
            throw new BusinessException(403, "该账号不是管理员");
        }
        if (!requireAdmin && Integer.valueOf(1).equals(teacher.getIsAdmin())) {
            // 管理员也可以从教师入口登录，但角色仍记为管理员
            requireAdmin = true;
        }

        if (!passwordService.verifyAndUpgrade(teacher, raw)) {
            throw new BusinessException(401, "账号或口令错误");
        }

        boolean isAdmin = Integer.valueOf(1).equals(teacher.getIsAdmin());
        String sessionRole = isAdmin ? Roles.ADMIN : Roles.TEACHER;
        String fullName = teacher.getTfullname() == null ? teacher.getTname() : teacher.getTfullname();
        boolean mustChange = Integer.valueOf(1).equals(teacher.getMustChangePass());
        writeSession(httpRequest, sessionRole, teacher.getId(), teacher.getTname(), fullName, mustChange);
        return new LoginResponse(sessionRole, teacher.getId(), teacher.getTname(), fullName, mustChange);
    }

    private void writeSession(HttpServletRequest httpRequest, String role, Long id,
                              String name, String fullName, boolean mustChangePass) {
        HttpSession session = httpRequest.getSession(true);
        session.setAttribute(SessionKeys.ROLE, role);
        session.setAttribute(SessionKeys.USER_ID, id);
        session.setAttribute(SessionKeys.USER_NAME, name);
        session.setAttribute(SessionKeys.FULL_NAME, fullName);
        session.setAttribute(SessionKeys.MUST_CHANGE_PASS, mustChangePass);
        session.setMaxInactiveInterval(4 * 60 * 60);
    }

    public LoginResponse currentUser(HttpServletRequest httpRequest) {
        HttpSession session = httpRequest.getSession(false);
        if (session == null || session.getAttribute(SessionKeys.ROLE) == null) {
            throw new BusinessException(401, "未登录");
        }
        return new LoginResponse(
                (String) session.getAttribute(SessionKeys.ROLE),
                (Long) session.getAttribute(SessionKeys.USER_ID),
                (String) session.getAttribute(SessionKeys.USER_NAME),
                (String) session.getAttribute(SessionKeys.FULL_NAME),
                Boolean.TRUE.equals(session.getAttribute(SessionKeys.MUST_CHANGE_PASS)));
    }

    public void logout(HttpServletRequest httpRequest) {
        HttpSession session = httpRequest.getSession(false);
        if (session != null) {
            session.invalidate();
        }
    }

    public void changePassword(ChangePasswordRequest request, HttpServletRequest httpRequest) {
        HttpSession session = httpRequest.getSession(false);
        if (session == null || session.getAttribute(SessionKeys.ROLE) == null) {
            throw new BusinessException(401, "未登录");
        }
        Long userId = (Long) session.getAttribute(SessionKeys.USER_ID);
        if (userId == null || userId == 0L) {
            throw new BusinessException(403, "内置管理员口令不可修改，请先在数据库中创建管理员账号");
        }

        Teacher teacher = teacherMapper.selectById(userId);
        if (teacher == null) {
            throw new BusinessException(404, "账号不存在");
        }
        if (!passwordService.verifyAndUpgrade(teacher, request.getOldPassword())) {
            throw new BusinessException(422, "原口令不正确");
        }

        Teacher patch = new Teacher();
        patch.setId(userId);
        patch.setTpass(passwordService.encode(request.getNewPassword()));
        patch.setMustChangePass(0);
        patch.setUpdatedAt(LocalDateTime.now());
        teacherMapper.updateById(patch);
        session.invalidate();
    }
}
