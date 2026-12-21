package com.bappul.bappul.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestTemplate;

@Configuration
//@RequiredArgsConstructor
public class RestTemplateConfig {

    @Bean
    public RestTemplate restTemplate() {
        RestTemplate restTemplate = new RestTemplate();
        
        // [핵심] Interceptor를 RestTemplate에 추가
        // AI 서비스 호출 시 이 Interceptor가 자동으로 ID Token을 헤더에 삽입합니다.
        //restTemplate.setInterceptors(Collections.singletonList(authInterceptor));
        
        return restTemplate;
    }
}