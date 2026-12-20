# 모아잡 BE

> 개발자 취업 준비 에이전트 플랫폼 **모아잡**의 백엔드
> 맞춤 공고 추천 · 공고 맞춤 이력서 수정 · 포트폴리오 피드백 · 희망 기업 준비도 · 마감 임박 알림

| 저장소 | 역할 |
|---|---|
| **moajob_BE** (이 저장소) | 회원 · 프로필 · 관심 공고 · 알림, AI 서버 중계 |
| [moajob_AI](https://github.com/moajob/moajob_AI) | 공고 수집 · 분석, LLM 호출 (FastAPI) |
| [moajob_FE](https://github.com/moajob/moajob_FE) | 웹 화면 (React) |

## 👤 내 역할

**백엔드 단독 담당.** 설계, 구현, 테스트, EC2 배포까지 맡았습니다.

## 🛠 기술 스택

| 구분 | 기술 |
|---|---|
| Language / Framework | Java 21, Spring Boot 3.5, Spring Security (OAuth2 Resource Server, JWT) |
| Data | Spring Data JPA, PostgreSQL 17, Flyway, H2 (PostgreSQL 모드, 개발 · 테스트) |
| 외부 연동 | Spring `RestClient` (AI 서버), AWS SES (SMTP 메일) |
| Test | JUnit 5, ArchUnit, MockRestServiceServer, `@DataJpaTest`, `@WebMvcTest` |
| Infra | AWS EC2, Docker Compose, Nginx |

## 🏗 아키텍처

```mermaid
flowchart LR
    U[사용자] -->|80| N[Nginx]
    N -->|/| FE[React 정적 파일]
    N -->|/api| BE[Spring Boot BE]
    BE --> DB[(PostgreSQL)]
    BE -->|HTTP 내부 호출| AI[FastAPI AI 서버]
    AI --> C[Claude API]
    AI --> D[(DynamoDB 공고)]
    L[수집기 Lambda] -->|매일 03시| D
```

- 한 대의 EC2에서 Docker Compose로 Nginx · BE · AI · PostgreSQL을 띄웁니다. **밖으로 여는 포트는 Nginx의 80번 하나**이고, BE · AI · DB는 내부 네트워크에서만 보입니다.
- FE와 BE를 같은 주소(Nginx)로 내보내서 CORS 설정이 필요 없습니다.

### 헥사고날 구조 (도메인별 패키지)

```
com.moajob.<domain>/
  domain/                 순수 자바 (프레임워크 import 금지)
  application/
    port/in/              유스케이스 인터페이스
    port/out/             밖으로 나가는 포트
    service/              유스케이스 구현, 트랜잭션 경계
  adapter/
    in/web/               컨트롤러, DTO
    out/persistence/      JPA 엔티티, 포트 구현
```

`user` · `job` · `resume` · `portfolio` · `company` · `interest` · `notification` 7개 도메인이 같은 틀을 씁니다.
의존 방향(domain은 아무것도 import하지 않음, application은 adapter를 모름, 다른 도메인은 `port/in`으로만 접근)은 **ArchUnit 테스트가 빌드마다 검사**합니다.

## ✨ 주요 기능

| ID | 기능 | BE가 하는 일 |
|---|---|---|
| F-01 | 회원 · 내 정보 | 회원가입 · 로그인(JWT), 프로필, 이력서 파일 → 텍스트 추출 |
| F-02, F-03 | 공고 조회 · 맞춤 추천 | 프로필로 AI 추천 요청, 희망 기업 우선, 대시보드 |
| F-04 | 이력서 수정 | 공고에 맞춘 이력서 수정 요청 · 결과 저장 |
| F-05 | 포트폴리오 피드백 | 텍스트 · GitHub 링크 · 파일로 피드백 요청 · 저장 |
| F-06 | 마감 임박 알림 | 매일 오전 9시 D-3 · D-1 대상 선정, 회원당 메일 1통, 중복 발송 방지 |
| F-07 | 희망 기업 | 희망 기업 저장(최대 10개), 준비도 · 준비 계획 |
| F-08 | 관심 공고 | 저장 · 삭제, 지원 상태(관심 → 준비 중 → 지원 완료) |

## 💡 설계에서 고민한 점

**1. AI 서버를 포트 하나 뒤로 숨기기**
AI 호출은 `AiServerPort` 하나로만 하고, 구현은 `AiServerHttpAdapter`에 둡니다. 개발 초기에는 LLM 응답 방식(동기 대기 / 작업 id 조회)이 정해지지 않았습니다. 그래서 포트만 먼저 정해 두고 서비스를 만들었고, 호출부를 한 곳에 모아 나중에 방식이 바뀌어도 어댑터만 고치면 되게 했습니다.

**2. 사용자 잘못과 서버 장애를 구분하는 에러 처리**
AI 서버 실패는 모두 `502 AI_SERVER_ERROR`로 바꾸되, 읽을 수 없는 파일이나 없는 GitHub 저장소처럼 **사용자가 고칠 수 있는 문제는 `400`으로 AI 문구를 그대로 전달**합니다. 사용자 입력 문제가 서버 장애처럼 보이지 않게 하기 위해서입니다.

**3. 도메인 모델과 JPA 엔티티 분리**
엔티티는 `adapter/out/persistence`에만 두고 포트 구현체가 도메인 객체와 변환합니다. 도메인 간에는 객체 참조 대신 id로 참조합니다.

**4. 운영과 같은 스키마로 테스트**
스키마는 Flyway로만 바꾸고 `ddl-auto: validate`를 씁니다. 개발 · 테스트는 H2 PostgreSQL 모드에서 운영과 같은 마이그레이션을 돌려서, 마이그레이션을 빠뜨리면 테스트가 바로 깨집니다.

**5. 시간 로직은 `Clock` 주입**
마감 알림처럼 날짜에 따라 결과가 달라지는 로직은 `Clock`을 주입해 테스트합니다. 저장은 UTC, D-n 계산은 한국 날짜 기준입니다.

## 🔧 트러블슈팅

### 운영에서만 AI 요청 본문이 사라지는 문제
- **상황:** 배포 후 대시보드가 502. AI 서버는 `400 Field required`를 돌려줬는데, 필드 이름조차 없었습니다. 본문이 통째로 비어 있었습니다.
- **원인:** JDK `HttpClient`는 기본으로 HTTP/2를 시도해 `Upgrade: h2c` 헤더를 보냅니다. AI 서버(uvicorn)는 이 업그레이드 요청의 본문을 버렸습니다. 테스트에서 쓴 `MockRestServiceServer`는 실제 네트워크를 타지 않아 이 문제를 잡지 못했습니다.
- **해결:** 실제 소켓으로 요청 헤더와 본문을 확인하는 `AiClientConfigTest`를 **먼저 작성해 실패를 재현**한 뒤, `HttpClient`를 HTTP/1.1로 고정했습니다.
- **배운 점:** Mock 테스트는 HTTP 프로토콜 수준의 문제를 보지 못합니다. 외부 연동은 실제 소켓을 쓰는 테스트가 따로 필요합니다.

### 컨테이너 안에서 AWS 리전을 못 찾는 문제
- **상황:** AI 컨테이너가 `NoRegionError`로 500.
- **원인:** `AWS_REGION`을 넘겼지만 boto3는 `AWS_DEFAULT_REGION`을 읽습니다.
- **해결:** Compose에서 두 이름으로 모두 넘겼습니다. 또 컨테이너가 EC2 IAM 역할을 받을 수 있도록 메타데이터 hop limit을 2로 올렸습니다.

## ✅ 테스트

도메인 단위 테스트, 서비스(포트 목), `@DataJpaTest`, `@WebMvcTest`, AI 연동, ArchUnit 구조 테스트까지 **테스트 170여 개**가 있습니다.

## 📚 문서

- [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md): 구조와 기능별 연동
- [docs/API.md](docs/API.md): API 명세
- [docs/DEPLOY.md](docs/DEPLOY.md): EC2 배포 절차
- [docs/SES.md](docs/SES.md): 메일 설정
- [docs/ROADMAP.md](docs/ROADMAP.md): 작업 목록
- [CLAUDE.md](CLAUDE.md): 작업 규칙 (사람 · AI 도구 공통)

## 실행

```bash
gradle wrapper --gradle-version 8.14.3   # 처음 한 번 (gradlew 생성)
export JWT_SECRET="$(openssl rand -base64 48)"   # 없으면 서버가 뜨지 않는다
./gradlew bootRun                         # http://localhost:8080
./gradlew test
```

| 환경변수 | 기본값 | 용도 |
|---|---|---|
| `JWT_SECRET` | 없음 (필수) | 토큰 서명 키. 32바이트 이상. 바꾸면 기존 토큰이 모두 무효가 된다 |
| `AI_SERVER_URL` | `http://127.0.0.1:8000` | AI 서버 주소 |
| `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` | 인메모리 H2 | DB 연결 |
| `JPA_DDL_AUTO` | `update` | 운영에서는 `validate` |
| `PORT` | `8080` | 서버 포트 |
| `SPRING_MAIL_HOST`, `SPRING_MAIL_PORT`, `SPRING_MAIL_USERNAME`, `SPRING_MAIL_PASSWORD` | 없음 | 마감 알림 메일(F-06)용 SMTP 서버(운영은 AWS SES, `docs/SES.md`). 없으면 메일을 보내지 않고 서버는 정상으로 뜬다 |
| `MAIL_FROM` | 없음 | 보내는 사람 주소. 없으면 메일을 보내지 않는다 |
| `MAIL_SMTP_AUTH`, `MAIL_SMTP_STARTTLS` | `true` | 로컬 테스트용 SMTP에서만 `false` |
| `FRONTEND_BASE_URL` | `http://localhost:5173` | 메일 안 바로가기 링크의 FE 주소 |
| `NOTIFICATION_SCHEDULER_ENABLED` | `true` | 매일 오전 9시(한국) 마감 알림. 서버를 여러 대 띄우면 한 대만 `true` |
