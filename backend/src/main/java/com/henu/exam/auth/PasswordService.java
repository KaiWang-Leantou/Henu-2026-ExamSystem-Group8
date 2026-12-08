package com.henu.exam.auth;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDateTime;

import com.henu.exam.entity.Teacher;
import com.henu.exam.mapper.TeacherMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

/**
 * 口令校验与升级（设计决策 D13）。
 *
 * 兼容旧数据：旧系统存的是 40 位 SHA1，登录成功后就地升级为 BCrypt。
 */
@Service
public class PasswordService {

    private static final Logger log = LoggerFactory.getLogger(PasswordService.class);

    private final TeacherMapper teacherMapper;
    private final PasswordEncoder encoder;

    public PasswordService(TeacherMapper teacherMapper, PasswordEncoder encoder) {
        this.teacherMapper = teacherMapper;
        this.encoder = encoder;
    }

    public String encode(String raw) {
        return encoder.encode(raw);
    }

    public boolean isBcrypt(String stored) {
        return stored != null
                && (stored.startsWith("$2a$") || stored.startsWith("$2b$") || stored.startsWith("$2y$"));
    }

    /** 纯比对，不写库，便于单元测试。 */
    public boolean matches(String raw, String stored) {
        if (raw == null || stored == null) {
            return false;
        }
        if (isBcrypt(stored)) {
            return encoder.matches(raw, stored);
        }
        return sha1(raw).equalsIgnoreCase(stored);
    }

    /**
     * 校验口令；若命中旧 SHA1 记录，则顺便升级为 BCrypt。
     *
     * @return 是否校验通过
     */
    public boolean verifyAndUpgrade(Teacher teacher, String raw) {
        String stored = teacher.getTpass();
        boolean ok = matches(raw, stored);
        if (ok && !isBcrypt(stored)) {
            Teacher patch = new Teacher();
            patch.setId(teacher.getId());
            patch.setTpass(encoder.encode(raw));
            patch.setUpdatedAt(LocalDateTime.now());
            persist(patch);
            teacher.setTpass(patch.getTpass());
            log.info("口令已从 SHA1 升级为 BCrypt: {}", teacher.getTname());
        }
        return ok;
    }

    /** 单独抽出来便于测试替换（测试里覆写此方法即可，不需要 mock 框架）。 */
    protected void persist(Teacher patch) {
        teacherMapper.updateById(patch);
    }

    public static String sha1(String raw) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-1");
            byte[] digest = md.digest(raw.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder(digest.length * 2);
            for (byte b : digest) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-1 不可用", e);
        }
    }
}
