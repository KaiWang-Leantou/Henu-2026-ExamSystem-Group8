package com.henu.exam.config;

import java.time.LocalDateTime;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.henu.exam.auth.PasswordService;
import com.henu.exam.entity.Teacher;
import com.henu.exam.mapper.TeacherMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

/**
 * 首次启动初始化管理员。
 *
 * 不把 BCrypt 哈希写死在 SQL 里：口令由 PasswordEncoder 现场生成，
 * 避免仓库中出现任何可用的口令哈希。
 */
@Component
public class DataInitializer implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    private static final String DEFAULT_ADMIN = "admin";
    private static final String DEFAULT_PASSWORD = "admin123";

    private final TeacherMapper teacherMapper;
    private final PasswordService passwordService;

    public DataInitializer(TeacherMapper teacherMapper, PasswordService passwordService) {
        this.teacherMapper = teacherMapper;
        this.passwordService = passwordService;
    }

    @Override
    public void run(ApplicationArguments args) {
        try {
            Long admins = teacherMapper.selectCount(
                    new LambdaQueryWrapper<Teacher>().eq(Teacher::getIsAdmin, 1));
            if (admins != null && admins > 0) {
                return;
            }
            Teacher admin = new Teacher();
            admin.setTname(DEFAULT_ADMIN);
            admin.setTpass(passwordService.encode(DEFAULT_PASSWORD));
            admin.setTfullname("系统管理员");
            admin.setIsAdmin(1);
            admin.setMustChangePass(1);
            admin.setCreatedAt(LocalDateTime.now());
            teacherMapper.insert(admin);

            log.warn("========================================================");
            log.warn("已创建初始管理员: {} / {}", DEFAULT_ADMIN, DEFAULT_PASSWORD);
            log.warn("首次登录后请立即修改口令（must_change_pass=1）");
            log.warn("========================================================");
        } catch (Exception e) {
            log.warn("跳过管理员初始化（数据库可能未就绪）: {}", e.getMessage());
        }
    }
}
