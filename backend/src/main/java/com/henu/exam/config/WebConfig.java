package com.henu.exam.config;

import com.henu.exam.common.Roles;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebConfig implements WebMvcConfigurer {

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(new LoginInterceptor())
                .addPathPatterns("/api/**")
                .excludePathPatterns(
                        "/api/auth/login",
                        "/api/ping",
                        "/api/health/**",
                        "/error")
                .order(1);

        registry.addInterceptor(new RoleInterceptor(Roles.ADMIN))
                .addPathPatterns("/api/admin/**")
                .order(2);

        registry.addInterceptor(new RoleInterceptor(Roles.ADMIN, Roles.TEACHER))
                .addPathPatterns("/api/teacher/**")
                .order(2);

        registry.addInterceptor(new RoleInterceptor(Roles.STUDENT))
                .addPathPatterns("/api/student/**")
                .order(2);
    }
}
