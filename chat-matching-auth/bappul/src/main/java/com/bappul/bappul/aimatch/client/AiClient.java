package com.bappul.bappul.aimatch.client;

import com.bappul.bappul.aimatch.dto.RecommendResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.util.retry.Retry;

import java.io.IOException;
import java.time.Duration;

@Slf4j
@Component
public class AiClient {

    private final WebClient webClient;
    private final Duration timeout;
    private final ObjectMapper om; // ObjectMapper 필드 추가

    // ★ 생성자 수정: ObjectMapper 주입받도록 변경
    public AiClient(
        @Value("${app.ai.base-url}") String baseUrl,
        @Value("${app.ai.timeout-ms:30000}") long timeoutMs,
        ObjectMapper om) { // ObjectMapper 주입
        
        this.timeout = Duration.ofMillis(timeoutMs);
        this.webClient = WebClient.builder().baseUrl(baseUrl).build();
        this.om = om; // ObjectMapper 초기화
    }

    // MatchingService에서 호출하는 메서드 (JSON Node를 받아 처리)
    public RecommendResponse recommendJsonNode(ObjectNode requestNode) {
        // 1. 응답을 String으로 먼저 받아서 오류를 명확히 포착
        String rawResponse = webClient.post()
            .uri("/match/recommend") 
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(requestNode) 
            .retrieve()
            .bodyToMono(String.class) // 응답을 String으로 받음
            .retryWhen(Retry.fixedDelay(2, Duration.ofMillis(200))) 
            .block(this.timeout);
            
        log.debug("AI RAW RESPONSE: {}", rawResponse);

        try {
            // 2. String을 DTO로 변환
            return om.readValue(rawResponse, RecommendResponse.class);
        } catch (IOException e) {
            // 3. 변환 오류 발생 시 강제 출력 후 RuntimeException으로 재변환
            log.error("!!! FATAL JSON MAPPING ERROR !!!");
            e.printStackTrace();
            throw new RuntimeException("AI 응답 역직렬화 실패: " + e.getMessage(), e);
        }
    }
}