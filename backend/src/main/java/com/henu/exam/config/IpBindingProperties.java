package com.henu.exam.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * IP 绑定开关（设计决策 D6）：正式考试用 strict，公网演示可切 record-only。
 */
@Component
@ConfigurationProperties(prefix = "exam.ip-binding")
public class IpBindingProperties {

    private boolean enabled = true;
    private String mode = "strict";

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public String getMode() {
        return mode;
    }

    public void setMode(String mode) {
        this.mode = mode;
    }
}
