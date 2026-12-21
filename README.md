# 밥플(Bappul) 백엔드 – 담당 기능 발췌

대학 캡스톤 팀 프로젝트 **밥플**(학식 주문 + 혼밥 매칭 플랫폼)의 백엔드 중, **제가 직접 작성한 코드만** 골라 옮긴 저장소입니다.
팀 저장소(비공개)의 git 기록을 기준으로, 제가 처음 만들었고 현재 코드의 상당 부분(30% 이상)이 제 작성인 파일만 포함했습니다.
다른 모듈이 빠진 발췌본이므로 **단독으로 빌드·실행되지는 않습니다.**

## 기술 스택
Java, Spring Boot, Spring Data JPA, MySQL, Redis, WebSocket(STOMP), JWT, OAuth2(Google), RestTemplate

## 담당 내용

### 1. AI 기반 혼밥 매칭 (`aimatch`)
- 매칭 시도(Attempt)와 상태(MatchingStatus) 관리, 매칭 실패 처리와 재매칭 기능
- AI 서버 호출 클라이언트(`AiClient`)와 추천 요청/응답 DTO
- 만료된 매칭을 정리하는 스케줄러(`MatchingCleanupScheduler`)
- 매칭 전용 DB와 코어 DB를 분리한 멀티 DataSource 설정
- AI 서버(Cloud Run) 호출용 인증 인터셉터

### 2. 실시간 채팅 (`chat`)
- 채팅방·메시지 엔티티, 저장소, 서비스
- REST 컨트롤러와 STOMP 컨트롤러
- WebSocket 설정, JWT 기반 STOMP 인증(`JwtStompAuthenticator`, `StompJwtChannelInterceptor`)

### 3. 포인트 시스템 (`point-system`, MSA 전환 이후)
- 포인트 적립·차감, 내역 조회 API
- 포인트 부족 시 자동 재대기 차단, 지급 시점 개선

### 4. 초기 개발
- 상점·메뉴 도메인 엔티티와 등록 기능의 초기 구현(이후 팀원이 확장)

## 개발 방식
일부 기능은 AI 코딩 도구(Claude Code)의 도움을 받아 구현했으며, 구조와 동작은 직접 검토했습니다.

## 실행 시 환경 변수
비밀 값과 서버 주소는 저장소에 포함하지 않았습니다.

| 변수 | 설명 |
|---|---|
| `app.ai.base-url` (`AI_BASE_URL`) | AI 서버 주소 |
| DB 접속 정보 | 별도 설정 파일로 주입 (저장소 미포함) |
