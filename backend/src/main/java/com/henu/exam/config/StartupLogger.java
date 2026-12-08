package com.henu.exam.config;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.TimeZone;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

/**
 * 启动时打印运行环境（设计决策 D3：全系统北京时间，出问题一眼定位）。
 */
@Component
public class StartupLogger implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(StartupLogger.class);

    @Override
    public void run(ApplicationArguments args) {
        TimeZone zone = TimeZone.getDefault();
        log.info("================ 运行环境 ================");
        log.info("Java      : {}", System.getProperty("java.version"));
        log.info("JVM 时区  : {} (offset {} 分)", zone.getID(), zone.getRawOffset() / 60000);
        log.info("当前时间  : {}", LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
        log.info("IPv4 优先 : {}", System.getProperty("java.net.preferIPv4Stack", "false"));
        log.info("==========================================");
    }
}
