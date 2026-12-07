# BE 작업 목록

상태: `[ ]` 할 일 · `[x]` 완료. 작업을 끝내면 체크하고 같은 커밋에 포함한다.

## 0. 뼈대 (이 문서와 함께 제공)
- [x] Gradle 프로젝트, 패키지 구조, 에러 처리
- [x] AI 서버 연동 포트·어댑터 + 테스트
- [x] ArchUnit 의존 방향 테스트
- [x] `gradle wrapper`로 `gradlew` 생성 후 커밋, `./gradlew test` 통과 확인

## 1. 기반
- [x] 운영 DB: PostgreSQL 17(도커, 2026-12-07 결정). Flyway 마이그레이션(`db/migration`), 개발·테스트는 H2 PostgreSQL 모드로 같은 마이그레이션 + `ddl-auto: validate`
- [x] 인증: 회원가입·로그인, JWT 발급·검증, 인증이 필요한 경로 설정, BCrypt
  - [x] 회원가입 `POST /api/users` (닉네임 + 비밀번호, BCrypt 해시, 닉네임 중복 409)
  - [x] 로그인 `POST /api/auth/login`: HS256 액세스 토큰 7일, 리프레시 토큰 없음
  - [x] 가입·로그인·헬스체크 말고는 토큰 필요, `GET /api/users/me`
- [x] ~~CORS 설정~~: 필요 없음. FE를 같은 EC2의 nginx에서 같은 주소로 내보낸다(2026-12-07 결정)
- [ ] 공통 응답·에러 규약을 FE와 맞춰 `docs/API.md` 작성 (초안 작성, FE 확인 전)

## 2. F-01 회원·내 정보 (user)
- [x] 도메인: User, Profile(기술 스택, 경력 연수, 희망 직무, 희망 지역)
- [ ] Profile 나머지(고용 형태, 학력, 프로젝트, 포트폴리오 링크): 쓰는 기능이 생길 때 추가
- [x] 회원가입·로그인·내 프로필 조회·수정 API
- [x] 이력서 파일 업로드 → `AiServerPort.extractText` → 텍스트 저장 (`PUT /api/resumes/me`, 회원당 하나, 원본 파일은 저장 안 함)
- [x] Profile → `AiProfile` 매퍼 (희망 기업은 F-07 후)

## 3. F-03, F-02 공고 (job)
- [x] `GET /api/jobs/recommendations`: 프로필로 `AiServerPort.recommend` 호출 
- [x] 공고 상세 `GET /api/jobs/{id}`: 본문은 AI `GET /jobs/{id}`, 적합도는 이 회원의 추천 결과에서 찾음(AI 상세의 적합도는 데모 프로필 기준이라 버림)
- [x] 메인 대시보드 `GET /api/dashboard` (FE A23, 2026-12-07 요청): 추천·희망 기업 준비도 조합

## 4. F-04 이력서 수정 (resume)
- [x] `POST /api/resumes/tailorings`: 공고 id + 이력서 텍스트 → `tailorResume` (동기 호출)
- [x] 결과 저장(수정본, changes, missingRequirements, unverifiedSkills) 및 조회. 원본 이력서는 저장하지 않음
- [ ] PDF 다운로드 (마크다운 → PDF)

## 5. F-05 포트폴리오 (portfolio)
- [x] `POST /api/portfolios/reviews`: 텍스트·GitHub 링크·올려 둔 내 포트폴리오 → `reviewPortfolio` (동기 호출, 목표 공고 선택)
- [x] 내 포트폴리오 파일 업로드(`PUT /api/portfolios/me`, 회원당 하나)
- [x] 결과 저장·조회(본인만, 목록은 근거·제안 제외)

## 6. F-07 희망 기업 (company)
- [x] 희망 기업 저장(회원별, 최대 10개 — 2026-12-07 결정, AI 준비도 API 한도와 같음). 추천·준비도·계획의 AI 프로필에 반영
- [x] 준비도 조회 → `companyReadiness`, 준비 계획 → `companyPlan`(동기 호출, 결과 저장, 내 이력서 자동 첨부)
- [x] 준비 계획에 포트폴리오 첨부

## 7. F-08 관심 공고 (interest)
- [x] 공고 저장·삭제, 지원 상태 변경(관심 → 준비 중 → 지원 완료), 추천 응답의 `saved`

## 8. F-06 마감 알림 (notification)
- [x] 알림 채널: 이메일(SMTP) — 2026-12-07 결정. D-n은 한국 날짜 기준
- [x] 스케줄러: 매일 오전 9시(한국) D-3, D-1 대상 선정 (관심 공고 중 지원 완료 제외 + 관심 공고가 아닌 맞춤 추천, 상시 채용 제외), 회원당 메일 한 통, 같은 알림 재발송 방지
- [x] 알림 내용: 공고 요약, 마감일, 이력서 수정 바로가기, 원문 링크 (일반 텍스트 메일)
- [x] 알림 설정(메일 주소, 켜기/끄기, D-n 변경) API
- [ ] 메일 주소 소유 확인(인증 메일). 지금은 형식만 본다
- [ ] 메일 안 FE 링크 경로(`/resumes/tailor?jobId=`, `/settings/notifications`) FE와 확인
- [x] 운영 메일: AWS SES(서울 리전) SMTP로 결정(2026-12-07). 설정 방법은 `docs/SES.md`
- [ ] SES 도메인 인증·SMTP 계정·프로덕션 액세스 요청 후 EC2 환경변수 설정 (`docs/SES.md` 1~5단계)

## 9. 배포
- [x] BE Dockerfile, `deploy/docker-compose.yml`(nginx·BE·AI·PostgreSQL 한 EC2, 밖으로는 80번만). 순서는 `docs/DEPLOY.md`
- [x] nginx `client_max_body_size 10m`, `proxy_read_timeout 130s` (`deploy/nginx.conf`)
- [ ] EC2에서 실제로 띄우기 (`docs/DEPLOY.md` 1~5단계: 인스턴스 크기, 보안 그룹, IAM 역할 + hop limit 2, 도커 설치, `.env`)
- [ ] EC2 IAM 역할: DynamoDB `moajob-jobs` 읽기 (`docs/DEPLOY.md` 1-3)
- [ ] HTTPS(도메인 연결 후 Let's Encrypt), DB 백업 자동화
- ALB는 쓰지 않는다(nginx가 앞단). 쓰게 되면 유휴 제한 시간 120초 이상

## 미정 (환희가 결정, 임의로 정하지 않기)
- LLM 응답 방식: 120초 동기 대기 / 작업 id 후 조회
- Profile 필드 이름 (BE 회원 정보 ↔ AI Profile)

## 제안 (확인 전 구현하지 않음)
- AI 수집기에 API 호출 실패 재시도 추가 요청 (명세 F-02 예외 항목)
