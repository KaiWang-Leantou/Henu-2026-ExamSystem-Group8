package com.henu.exam.file;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.security.DigestInputStream;
import java.security.MessageDigest;
import java.util.Locale;
import java.util.UUID;

import com.henu.exam.common.BusinessException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/**
 * 本地文件存储（设计文档 9.4）。
 *
 * 目录结构：{root}/{examId}/paper/            试卷
 *           {root}/{examId}/{studentId}/     学生答案与附件
 *
 * 安全：存储名用 UUID，原始文件名只入库；解析路径时校验是否仍在根目录内。
 */
@Service
public class FileStorageService {

    private static final Logger log = LoggerFactory.getLogger(FileStorageService.class);

    private final Path root;

    public FileStorageService(@Value("${exam.file.root:data/exam}") String rootDir) {
        this.root = Paths.get(rootDir).toAbsolutePath().normalize();
        try {
            Files.createDirectories(root);
        } catch (IOException e) {
            throw new IllegalStateException("无法创建文件根目录: " + root, e);
        }
        log.info("文件存储根目录: {}", root);
    }

    public Path getRoot() {
        return root;
    }

    /**
     * 保存上传文件。
     *
     * @return 相对路径（存库用），形如 "12/paper/3f2a.docx"
     */
    public StoredFile store(Long examId, Long studentId, String origName,
                            InputStream in, long maxBytes) {
        String safeName = sanitize(origName);
        String ext = extensionOf(safeName);
        String storedName = UUID.randomUUID().toString().replace("-", "") + ext;

        Path dir = studentId == null
                ? root.resolve(String.valueOf(examId)).resolve("paper")
                : root.resolve(String.valueOf(examId)).resolve(String.valueOf(studentId));
        Path target = dir.resolve(storedName).normalize();
        if (!target.startsWith(root)) {
            throw new BusinessException(422, "非法的存储路径");
        }

        try {
            Files.createDirectories(dir);
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            long[] counter = new long[1];
            try (DigestInputStream dis = new DigestInputStream(in, digest)) {
                Files.copy(new LimitedInputStream(dis, maxBytes, counter),
                        target, StandardCopyOption.REPLACE_EXISTING);
            }
            String sha256 = toHex(digest.digest());
            String relative = root.relativize(target).toString().replace('\\', '/');
            return new StoredFile(relative, safeName, counter[0], sha256);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            throw new BusinessException(500, "文件保存失败: " + e.getMessage());
        }
    }

    public Path resolve(String relativePath) {
        Path path = root.resolve(relativePath).normalize();
        if (!path.startsWith(root)) {
            throw new BusinessException(422, "非法的文件路径");
        }
        return path;
    }

    public boolean exists(String relativePath) {
        try {
            return Files.exists(resolve(relativePath));
        } catch (Exception e) {
            return false;
        }
    }

    public void deleteQuietly(String relativePath) {
        try {
            Files.deleteIfExists(resolve(relativePath));
        } catch (Exception e) {
            log.warn("删除文件失败: {}", relativePath);
        }
    }

    public static String extensionOf(String name) {
        if (name == null) {
            return "";
        }
        int dot = name.lastIndexOf('.');
        if (dot < 0 || dot == name.length() - 1) {
            return "";
        }
        return name.substring(dot).toLowerCase(Locale.ROOT);
    }

    private static String sanitize(String name) {
        if (name == null || name.isBlank()) {
            return "unnamed";
        }
        String base = name.replace('\\', '/');
        int slash = base.lastIndexOf('/');
        if (slash >= 0) {
            base = base.substring(slash + 1);
        }
        base = base.replaceAll("[\\r\\n\\t]", "").trim();
        if (base.length() > 120) {
            String ext = extensionOf(base);
            base = base.substring(0, 120 - ext.length()) + ext;
        }
        return base.isEmpty() ? "unnamed" : base;
    }

    private static String toHex(byte[] bytes) {
        StringBuilder sb = new StringBuilder(bytes.length * 2);
        for (byte b : bytes) {
            sb.append(String.format("%02x", b));
        }
        return sb.toString();
    }

    public static final class StoredFile {
        public final String relativePath;
        public final String origName;
        public final long size;
        public final String sha256;

        StoredFile(String relativePath, String origName, long size, String sha256) {
            this.relativePath = relativePath;
            this.origName = origName;
            this.size = size;
            this.sha256 = sha256;
        }
    }

    /** 读取时限制最大字节数，防止超大文件打满磁盘。 */
    private static final class LimitedInputStream extends java.io.FilterInputStream {
        private final long max;
        private final long[] counter;
        private long read;

        LimitedInputStream(InputStream in, long max, long[] counter) {
            super(in);
            this.max = max;
            this.counter = counter;
        }

        @Override
        public int read() throws IOException {
            int b = super.read();
            if (b >= 0) {
                bump(1);
            }
            return b;
        }

        @Override
        public int read(byte[] b, int off, int len) throws IOException {
            int n = super.read(b, off, len);
            if (n > 0) {
                bump(n);
            }
            return n;
        }

        private void bump(int n) throws IOException {
            read += n;
            counter[0] = read;
            if (read > max) {
                throw new IOException("文件超过大小上限 " + max + " 字节");
            }
        }
    }
}
