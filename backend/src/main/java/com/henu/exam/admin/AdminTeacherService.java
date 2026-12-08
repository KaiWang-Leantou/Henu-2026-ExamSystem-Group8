package com.henu.exam.admin;

import java.security.SecureRandom;
import java.time.LocalDateTime;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.henu.exam.admin.dto.PasswordResetResult;
import com.henu.exam.admin.dto.TeacherCreateRequest;
import com.henu.exam.admin.dto.TeacherUpdateRequest;
import com.henu.exam.admin.dto.TeacherVO;
import com.henu.exam.auth.PasswordService;
import com.henu.exam.common.BusinessException;
import com.henu.exam.common.PageResult;
import com.henu.exam.entity.Teacher;
import com.henu.exam.mapper.TeacherMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AdminTeacherService {

    private static final String ALPHABET = "abcdefghijkmnpqrstuvwxyz23456789";
    private static final SecureRandom RANDOM = new SecureRandom();

    private final TeacherMapper teacherMapper;
    private final PasswordService passwordService;

    public AdminTeacherService(TeacherMapper teacherMapper, PasswordService passwordService) {
        this.teacherMapper = teacherMapper;
        this.passwordService = passwordService;
    }

    public PageResult<TeacherVO> page(int page, int size, String keyword) {
        int p = Math.max(page, 1);
        int s = Math.min(Math.max(size, 1), 200);
        LambdaQueryWrapper<Teacher> wrapper = new LambdaQueryWrapper<Teacher>()
                .isNull(Teacher::getDeletedAt)
                .orderByDesc(Teacher::getId);
        if (keyword != null && !keyword.isBlank()) {
            String k = keyword.trim();
            wrapper.and(w -> w.like(Teacher::getTname, k).or().like(Teacher::getTfullname, k));
        }
        Page<Teacher> result = teacherMapper.selectPage(new Page<>(p, s), wrapper);
        return PageResult.of(result.getTotal(),
                result.getRecords().stream().map(TeacherVO::from).toList());
    }

    @Transactional
    public PasswordResetResult create(TeacherCreateRequest request) {
        Long exists = teacherMapper.selectCount(new LambdaQueryWrapper<Teacher>()
                .eq(Teacher::getTname, request.getTname().trim()));
        if (exists != null && exists > 0) {
            throw new BusinessException(409, "登录名已存在");
        }

        String initial = randomPassword();
        Teacher teacher = new Teacher();
        teacher.setTname(request.getTname().trim());
        teacher.setTfullname(request.getTfullname().trim());
        teacher.setTpass(passwordService.encode(initial));
        teacher.setIsAdmin(request.isAdmin() ? 1 : 0);
        teacher.setMustChangePass(1);
        teacher.setCreatedAt(LocalDateTime.now());
        teacherMapper.insert(teacher);

        return new PasswordResetResult(teacher.getId(), teacher.getTname(), initial);
    }

    @Transactional
    public void update(Long id, TeacherUpdateRequest request) {
        Teacher teacher = requireActive(id);
        if (Integer.valueOf(1).equals(teacher.getIsAdmin()) && !request.isAdmin()) {
            ensureNotLastAdmin(id);
        }
        Teacher patch = new Teacher();
        patch.setId(id);
        patch.setTfullname(request.getTfullname().trim());
        patch.setIsAdmin(request.isAdmin() ? 1 : 0);
        patch.setUpdatedAt(LocalDateTime.now());
        teacherMapper.updateById(patch);
    }

    @Transactional
    public void delete(Long id, Long currentUserId) {
        if (id.equals(currentUserId)) {
            throw new BusinessException(422, "不能删除当前登录的账号");
        }
        Teacher teacher = requireActive(id);
        if (Integer.valueOf(1).equals(teacher.getIsAdmin())) {
            ensureNotLastAdmin(id);
        }
        Teacher patch = new Teacher();
        patch.setId(id);
        patch.setDeletedAt(LocalDateTime.now());
        patch.setUpdatedAt(LocalDateTime.now());
        teacherMapper.updateById(patch);
    }

    @Transactional
    public PasswordResetResult resetPassword(Long id) {
        Teacher teacher = requireActive(id);
        String initial = randomPassword();
        Teacher patch = new Teacher();
        patch.setId(id);
        patch.setTpass(passwordService.encode(initial));
        patch.setMustChangePass(1);
        patch.setUpdatedAt(LocalDateTime.now());
        teacherMapper.updateById(patch);
        return new PasswordResetResult(id, teacher.getTname(), initial);
    }

    private Teacher requireActive(Long id) {
        Teacher teacher = teacherMapper.selectById(id);
        if (teacher == null || teacher.getDeletedAt() != null) {
            throw new BusinessException(404, "账号不存在");
        }
        return teacher;
    }

    private void ensureNotLastAdmin(Long excludeId) {
        Long admins = teacherMapper.selectCount(new LambdaQueryWrapper<Teacher>()
                .eq(Teacher::getIsAdmin, 1)
                .isNull(Teacher::getDeletedAt)
                .ne(Teacher::getId, excludeId));
        if (admins == null || admins == 0) {
            throw new BusinessException(422, "至少需要保留一个管理员");
        }
    }

    private String randomPassword() {
        StringBuilder sb = new StringBuilder(8);
        for (int i = 0; i < 8; i++) {
            sb.append(ALPHABET.charAt(RANDOM.nextInt(ALPHABET.length())));
        }
        return sb.toString();
    }
}
