package com.henu.exam.audit;

import java.time.LocalDateTime;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.henu.exam.common.PageResult;
import com.henu.exam.entity.AuditLog;
import com.henu.exam.mapper.AuditLogMapper;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Service;

@Service
public class AuditService {

    private final AuditLogMapper auditLogMapper;

    public AuditService(AuditLogMapper auditLogMapper) {
        this.auditLogMapper = auditLogMapper;
    }

    public void log(HttpServletRequest request, Long actorId, String actorRole,
                    String action, String target, String detail) {
        try {
            AuditLog log = new AuditLog();
            log.setActorId(actorId);
            log.setActorRole(actorRole);
            log.setAction(action);
            log.setTarget(target);
            log.setDetail(detail);
            log.setIp(com.henu.exam.common.IpUtils.getClientIp(request));
            log.setCreatedAt(LocalDateTime.now());
            auditLogMapper.insert(log);
        } catch (Exception ignored) {
            // 审计失败不影响主流程
        }
    }

    public PageResult<AuditLog> page(int page, int size, String action) {
        LambdaQueryWrapper<AuditLog> wrapper = new LambdaQueryWrapper<AuditLog>()
                .orderByDesc(AuditLog::getId);
        if (action != null && !action.isBlank()) {
            wrapper.eq(AuditLog::getAction, action.trim());
        }
        Page<AuditLog> result = auditLogMapper.selectPage(new Page<>(page, size), wrapper);
        return PageResult.of(result.getTotal(), result.getRecords());
    }
}
