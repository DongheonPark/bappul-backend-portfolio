package com.bappul.bappul.config;

import com.google.auth.oauth2.GoogleCredentials;
import com.google.auth.oauth2.IdTokenCredentials;
import com.google.auth.oauth2.IdTokenProvider;
import org.springframework.http.HttpRequest;
import org.springframework.http.client.ClientHttpRequestExecution;
import org.springframework.http.client.ClientHttpRequestInterceptor;
import org.springframework.http.client.ClientHttpResponse;
import java.io.IOException;

/**
 * Google Cloud Run 서비스(AI 로직) 호출 시 ID Token을 자동으로 삽입하는 Interceptor
 */
//@Component
public class GoogleCloudRunAuthInterceptor implements ClientHttpRequestInterceptor {

    private static final String AI_ENDPOINT_ROOT =
            "${AI_BASE_URL}" /* 실제 주소는 환경 변수로 주입 */;

    private final IdTokenCredentials idTokenCredentials;

    public GoogleCloudRunAuthInterceptor() {
        try {
            // Application Default Credentials 불러오기
            GoogleCredentials credentials = GoogleCredentials.getApplicationDefault();

            // IdTokenProvider로 캐스팅 가능해야 함 (Service Account 기반이어야 함)
            if (!(credentials instanceof IdTokenProvider)) {
                throw new IllegalStateException("이 자격 증명은 ID 토큰을 지원하지 않습니다. " +
                        "Service Account 기반으로 실행 중인지 확인하세요.");
            }

            // IdTokenCredentials 생성 (공식 권장 방식)
            this.idTokenCredentials = IdTokenCredentials.newBuilder()
                    .setIdTokenProvider((IdTokenProvider) credentials)
                    .setTargetAudience(AI_ENDPOINT_ROOT)
                    .build();

        } catch (IOException e) {
            throw new RuntimeException(
                    "AI 서비스 인증을 위한 GoogleCredentials 초기화 실패. " +
                    "'gcloud auth application-default login' 명령으로 로그인 상태를 확인하세요.",
                    e
            );
        }
    }

    @Override
    public ClientHttpResponse intercept(
            HttpRequest request,
            byte[] body,
            ClientHttpRequestExecution execution) throws IOException {

        // ID Token을 가져와 Authorization 헤더에 추가
        String idToken = idTokenCredentials.getIdToken().getTokenValue();
        request.getHeaders().setBearerAuth(idToken);

        return execution.execute(request, body);
    }
}
