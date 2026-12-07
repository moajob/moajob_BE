# 아키텍처

## 1. 시스템 구성

```
nginx (EC2, 80번) ── / ──▶ 프론트 정적 파일(React dist)
   ↓ /api/**
백엔드 (Spring Boot, 같은 EC2)  ──▶ DB (H2 개발 / PostgreSQL 운영, 같은 EC2 도커)
   ↓ HTTP 내부 호출 (127.0.0.1:8000)
AI 서버 (FastAPI, 같은 EC2) ──▶ Claude API
   └─ DynamoDB moajob-jobs (공고)

수집기 Lambda moajob-collector ── 매일 03:00(KST) ──▶ DynamoDB moajob-jobs
```

- 한 EC2에서 docker compose로 모두 띄운다(`docs/DEPLOY.md`). 밖으로는 nginx의 80번만 연다. FE와 BE가 같은 주소라 CORS가 필요 없다.
- 공고 데이터는 AI 쪽이 수집해 DynamoDB에 넣는다. BE는 공고를 직접 수집하지 않고 `POST /ai/recommend`와 `GET /jobs/{id}`로 읽는다.
- 회원·프로필·희망 기업·관심 공고·알림은 BE의 DB가 원본이다.

## 2. 패키지 구조

```
src/main/java/com/moajob/
  MoajobApplication.java
  global/
    error/        ErrorCode, BusinessException, ErrorResponse, GlobalExceptionHandler
    config/       AiServerProperties, AiClientConfig
  ai/             AI 서버 연동 (모든 도메인이 공유)
    application/port/out/   AiServerPort, AiProfile
    adapter/out/            AiServerHttpAdapter
  user/           F-01 회원·내 정보
  job/            F-02 공고 조회, F-03 맞춤 추천
  resume/         F-04 공고 맞춤 이력서 수정
  portfolio/      F-05 포트폴리오 피드백
  company/        F-07 희망 기업 맞춤 설계
  interest/       F-08 관심 공고 관리
  notification/   F-06 마감 임박 알림
    └ 각 도메인: domain / application(port/in, port/out, service) / adapter(in/web, out/persistence)
```

`.gitkeep`이 있는 폴더는 아직 구현 전이다. 구현할 때 `.gitkeep`을 지운다.

## 3. 의존 방향

```
adapter.in ──▶ application.port.in ◀── application.service ──▶ application.port.out ◀── adapter.out
                                              │
                                              ▼
                                           domain
```

화살표는 "import한다"는 뜻이다. `domain`은 아무것도 import하지 않는다.
`ArchitectureTest`(ArchUnit)가 이 방향을 빌드마다 검사한다.

## 4. 기능 ↔ 도메인 ↔ AI 연동

| 기능 | 도메인 | BE가 하는 일 | AI 호출 |
|---|---|---|---|
| F-01 | user | 회원가입·로그인, 프로필 저장, 이력서 파일 업로드 | `/ai/extract-text` (파일 → 텍스트) |
| F-02 | job | 공고 조회·상세 중계 | `/jobs/{id}`, 수집·분석은 AI 쪽 배치 |
| F-03 | job | 로그인 사용자 프로필로 추천 요청, 희망 기업 우선 | `/ai/recommend` |
| F-04 | resume | 이력서 수정 요청·결과 저장, PDF 다운로드 | `/ai/resume` |
| F-05 | portfolio | 포트폴리오 피드백 요청·결과 저장 | `/ai/portfolio` |
| F-06 | notification | D-3, D-1 대상 선정, 발송, 설정 | 없음 (공고 마감일은 job에서) |
| F-07 | company | 희망 기업 저장, 준비도·준비 계획 요청 | `/ai/companies`, `/ai/company` |
| F-08 | interest | 공고 저장, 지원 상태 변경 | 없음 |

## 5. 설계 메모

- 알림 대상은 "추천 공고 + 관심 공고 중 지원 완료가 아닌 것"이다. F-08의 상태가 F-06의 필터가 되므로 `notification`은 `interest`의 `port/in`을 통해 조회한다.
- 마감 시각은 AI의 `expiresAt`(유닉스 초, 0이면 상시 채용)을 그대로 받는다. 상시 채용은 알림 대상에서 뺀다.
- 스케줄러는 `notification`의 `adapter/in`(스케줄 트리거)에 두고, 실제 로직은 유스케이스로 호출한다. 시간은 `Clock`을 주입해 테스트한다.
- LLM 호출은 수십 초 걸린다. 처음에는 동기 호출로 만들고, 호출부를 서비스 한 곳에 모아 두어 나중에 작업 id 방식으로 바꿀 수 있게 한다.
