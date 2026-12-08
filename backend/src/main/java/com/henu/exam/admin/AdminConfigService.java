package com.henu.exam.admin;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.henu.exam.admin.dto.ConfigItem;
import com.henu.exam.common.BusinessException;
import com.henu.exam.entity.Config;
import com.henu.exam.mapper.ConfigMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AdminConfigService {

    /** 允许修改的配置项：key -> 展示信息（label, type, options） */
    private static final Map<String, String[]> SCHEMA = new LinkedHashMap<>();

    static {
        SCHEMA.put("ip.binding.enabled", new String[]{"IP 绑定开关", "boolean", "true,false"});
        SCHEMA.put("ip.binding.mode", new String[]{"IP 绑定模式", "select", "strict,record-only"});
        SCHEMA.put("grading.multi.mode", new String[]{"多选题给分", "select", "half,strict,proportion"});
        SCHEMA.put("exam.timegap.minutes", new String[]{"手动开考允许偏差（分钟）", "number", ""});
        SCHEMA.put("file.max.size", new String[]{"上传大小上限（字节）", "number", ""});
    }

    private final ConfigMapper configMapper;

    public AdminConfigService(ConfigMapper configMapper) {
        this.configMapper = configMapper;
    }

    public List<ConfigItem> list() {
        Map<String, String> values = new LinkedHashMap<>();
        for (Config c : configMapper.selectList(null)) {
            values.put(c.getCfgKey(), c.getCfgValue());
        }
        List<ConfigItem> items = new ArrayList<>();
        SCHEMA.forEach((key, meta) -> items.add(new ConfigItem(
                key,
                values.getOrDefault(key, ""),
                meta[0], meta[1], meta[2])));
        return items;
    }

    public String get(String key, String defaultValue) {
        Config c = configMapper.selectById(key);
        return c == null || c.getCfgValue() == null ? defaultValue : c.getCfgValue();
    }

    @Transactional
    public void update(Map<String, String> values) {
        values.forEach((key, value) -> {
            if (!SCHEMA.containsKey(key)) {
                throw new BusinessException(422, "未知配置项: " + key);
            }
            validate(key, value);
        });
        values.forEach((key, value) -> {
            Config c = new Config();
            c.setCfgKey(key);
            c.setCfgValue(value == null ? "" : value.trim());
            c.setUpdatedAt(LocalDateTime.now());
            if (configMapper.selectById(key) == null) {
                configMapper.insert(c);
            } else {
                configMapper.updateById(c);
            }
        });
    }

    private void validate(String key, String value) {
        String[] meta = SCHEMA.get(key);
        String type = meta[1];
        if ("boolean".equals(type) && !"true".equals(value) && !"false".equals(value)) {
            throw new BusinessException(422, key + " 只能为 true 或 false");
        }
        if ("number".equals(type)) {
            try {
                int v = Integer.parseInt(value);
                if (v < 0) {
                    throw new NumberFormatException();
                }
            } catch (NumberFormatException e) {
                throw new BusinessException(422, key + " 必须为非负整数");
            }
        }
        if ("select".equals(type) && !List.of(meta[2].split(",")).contains(value)) {
            throw new BusinessException(422, key + " 取值不合法");
        }
    }

    public boolean ipBindingEnabled() {
        return Boolean.parseBoolean(get("ip.binding.enabled", "true"));
    }

    public String ipBindingMode() {
        return get("ip.binding.mode", "strict");
    }
}
