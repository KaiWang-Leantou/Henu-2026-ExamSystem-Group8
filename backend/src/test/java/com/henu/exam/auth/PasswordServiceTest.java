package com.henu.exam.auth;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.henu.exam.entity.Teacher;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

/**
 * 口令校验与惰性升级的单元测试。
 *
 * 不依赖 Spring 容器与 Mock 框架：通过覆写 persist() 捕获落库动作。
 */
class PasswordServiceTest {

    /** 旧系统内置管理员口令哈希：sha1("admin") */
    private static final String SHA1_ADMIN = "d033e22ae348aeb5660fc2140aec35850c4da997";

    private final PasswordEncoder encoder = new BCryptPasswordEncoder();

    private PasswordService service;
    private Teacher persisted;

    @BeforeEach
    void setUp() {
        persisted = null;
        service = new PasswordService(null, encoder) {
            @Override
            protected void persist(Teacher patch) {
                persisted = patch;
            }
        };
    }

    private Teacher teacher(String name, String storedPass) {
        Teacher t = new Teacher();
        t.setId(1L);
        t.setTname(name);
        t.setTpass(storedPass);
        return t;
    }

    @Test
    void bcryptMatches() {
        String hash = encoder.encode("admin123");
        assertTrue(service.matches("admin123", hash));
        assertFalse(service.matches("admin124", hash));
    }

    @Test
    void sha1LegacyMatches() {
        assertTrue(service.matches("admin", SHA1_ADMIN));
        assertFalse(service.matches("adminx", SHA1_ADMIN));
        // 大小写不敏感（写入是 %02x，历史数据可能为大写）
        assertTrue(service.matches("admin", SHA1_ADMIN.toUpperCase()));
    }

    @Test
    void nullSafe() {
        assertFalse(service.matches(null, SHA1_ADMIN));
        assertFalse(service.matches("admin", null));
    }

    @Test
    void legacyLoginUpgradesToBcrypt() {
        Teacher t = teacher("teacher1", SHA1_ADMIN);

        assertTrue(service.verifyAndUpgrade(t, "admin"));
        assertNotNull(persisted, "旧哈希登录后应触发一次落库");
        assertTrue(service.isBcrypt(persisted.getTpass()), "落库的口令应为 BCrypt");
        assertTrue(service.isBcrypt(t.getTpass()), "内存中的口令也应更新");
        assertTrue(service.matches("admin", t.getTpass()), "升级后仍能校验通过");
    }

    @Test
    void bcryptLoginDoesNotRewrite() {
        Teacher t = teacher("teacher2", encoder.encode("hello123"));

        assertTrue(service.verifyAndUpgrade(t, "hello123"));
        assertNull(persisted, "已经是 BCrypt 时不应重复写库");
    }

    @Test
    void wrongPasswordRejected() {
        Teacher t = teacher("teacher3", encoder.encode("hello123"));

        assertFalse(service.verifyAndUpgrade(t, "hello124"));
        assertNull(persisted, "口令错误时不应写库");
    }
}
