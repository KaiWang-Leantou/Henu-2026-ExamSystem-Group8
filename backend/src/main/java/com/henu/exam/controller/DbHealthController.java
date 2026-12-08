package com.henu.exam.controller;

import java.sql.Connection;
import java.util.LinkedHashMap;
import java.util.Map;

import javax.sql.DataSource;

import com.henu.exam.common.ApiResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 数据库连通性探针（无需登录），用于快速定位"后端起来了但连不上库"。
 */
@RestController
@RequestMapping("/api/health")
public class DbHealthController {

    private final DataSource dataSource;

    public DbHealthController(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @GetMapping("/db")
    public ApiResult<Map<String, Object>> db() {
        Map<String, Object> data = new LinkedHashMap<>();
        try (Connection conn = dataSource.getConnection()) {
            data.put("connected", true);
            data.put("database", conn.getCatalog());
            data.put("product", conn.getMetaData().getDatabaseProductName()
                    + " " + conn.getMetaData().getDatabaseProductVersion());
        } catch (Exception e) {
            Throwable root = e;
            while (root.getCause() != null && root.getCause() != root) {
                root = root.getCause();
            }
            data.put("connected", false);
            data.put("error", root.getMessage() == null ? root.getClass().getSimpleName() : root.getMessage());
            data.put("hint", "先启动 MySQL（exam-bundle\\mysql-5.6.16-win32\\xq-startup.bat），再执行 backend\\init-db.cmd");
        }
        return ApiResult.ok(data);
    }
}
