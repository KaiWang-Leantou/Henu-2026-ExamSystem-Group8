package com.henu.exam.common;

import jakarta.servlet.http.HttpServletRequest;

/**
 * 客户端 IP 提取。
 *
 * 本系统只支持 IPv4（设计决策 D4）：
 * 1. 若经过 Nginx，优先取 X-Forwarded-For 的第一个合法 IPv4；
 * 2. 否则取 getRemoteAddr()；
 * 3. 任何无法解析为合法 IPv4 的值一律丢弃，防止伪造。
 */
public final class IpUtils {

    private static final String[] HEADERS = {"X-Forwarded-For", "X-Real-IP"};

    private IpUtils() {
    }

    public static String getClientIp(HttpServletRequest request) {
        for (String header : HEADERS) {
            String value = request.getHeader(header);
            if (value == null || value.isBlank()) {
                continue;
            }
            String first = value.split(",")[0].trim();
            if (isValidIpv4(first)) {
                return first;
            }
        }
        String remote = request.getRemoteAddr();
        return isValidIpv4(remote) ? remote : "";
    }

    public static boolean isValidIpv4(String ip) {
        if (ip == null) {
            return false;
        }
        String[] parts = ip.split("\\.");
        if (parts.length != 4) {
            return false;
        }
        for (String part : parts) {
            if (part.isEmpty() || part.length() > 3) {
                return false;
            }
            try {
                int value = Integer.parseInt(part);
                if (value < 0 || value > 255) {
                    return false;
                }
            } catch (NumberFormatException e) {
                return false;
            }
        }
        return true;
    }
}
