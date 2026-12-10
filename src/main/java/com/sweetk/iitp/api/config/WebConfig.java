package com.sweetk.iitp.api.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebConfig implements WebMvcConfigurer {

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        // 공개 조회 API 라 다른 사이트의 화면에서도 부를 수 있게 출처는 제한하지 않는다(인증은 요청 머리의 API 키,
        // 쿠키·자격 증명은 쓰지 않는다). 제공하는 메서드는 조회뿐이라 GET·HEAD 만 연다.
        registry.addMapping("/api/**")
                .allowedOrigins("*")
                .allowedMethods("GET", "HEAD")
                .allowedHeaders("*")
                .maxAge(3600);
    }
} 