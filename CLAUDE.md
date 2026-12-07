# moajob_BE — Claude Code 작업 규칙

모아잡(개발자 취업 준비 에이전트 플랫폼)의 백엔드. 이 문서는 AI 코딩 도구(Claude Code 등)와 팀원이 같은 규칙으로 작업하기 위한 것이다.
작업 전에 이 문서와 `docs/ARCHITECTURE.md`, `docs/ROADMAP.md`를 읽는다.

## 1. 프로젝트 한눈에

- 역할: 회원·내 정보, 관심 공고, 알림을 직접 처리하고, 공고 분석·추천·이력서 수정·포트폴리오 피드백은 **AI 서버(moajob_AI)** 를 호출해 중계한다.
- 기획안: 구글 문서 "모아잡 기획안 및 기능 명세서 (초안)". 기능 ID(F-01~F-08)를 코드·커밋·이슈에서 그대로 쓴다.
- 관련 리포: `moajob/moajob_AI`(AI·수집기, Python), `moajob/moajob_FE`(React). BE의 API 명세는 FE와 맞춰 `docs/`에 둔다.
- 스택: Java 21, Spring Boot 3.5, Gradle(Groovy), Spring Data JPA, Spring Web `RestClient`. 개발·테스트 DB는 H2(PostgreSQL 모드), 운영 DB는 PostgreSQL. 스키마는 Flyway. 배포는 EC2 한 대에 docker compose(`docs/DEPLOY.md`).

## 2. 명령어

```bash
./gradlew bootRun          # 로컬 실행 (포트 8080, H2 인메모리)
./gradlew test             # 전체 테스트 (ArchitectureTest 포함)
./gradlew build            # 컴파일 + 테스트 + jar
```

`gradlew`가 없으면 로컬에서 `gradle wrapper --gradle-version 8.14.3`로 한 번 만들고 커밋한다.
커밋 전에 `./gradlew test`가 통과해야 한다. 실패하는 테스트를 지우거나 `@Disabled`로 넘기지 않는다.

## 3. 아키텍처: 헥사고날 + 도메인별 패키지

도메인마다 아래 모양을 똑같이 쓴다. 새 도메인도 같은 틀로 만든다.

```
com.moajob.<domain>/
  domain/                  순수 자바. 엔티티·값 객체·도메인 규칙. 프레임워크 import 금지
  application/
    port/in/               유스케이스 인터페이스 (예: SignUpUseCase)
    port/out/              밖으로 나가는 포트 (예: UserRepositoryPort)
    service/               유스케이스 구현. 트랜잭션 경계(@Transactional)는 여기
  adapter/
    in/web/                컨트롤러, 요청·응답 DTO
    out/persistence/       JPA 엔티티, Spring Data 리포지터리, 포트 구현
    out/<외부>/            그 밖의 외부 연동 어댑터(이메일 발송 등)
```

도메인: `user`(F-01) · `job`(F-02, F-03) · `resume`(F-04) · `portfolio`(F-05) · `company`(F-07) · `interest`(F-08) · `notification`(F-06) · `ai`(AI 서버 연동 공통) · `global`(에러·설정).

### 의존 방향 (ArchitectureTest가 강제한다)

1. `domain`은 `application`, `adapter`, Spring, JPA, Jackson을 import하지 않는다.
2. `application`은 `adapter`를 import하지 않는다. 밖과는 `port/out` 인터페이스로만 대화한다.
3. `adapter/in`은 `adapter/out`을 직접 부르지 않는다. 항상 `port/in`(유스케이스)을 거친다.
4. 다른 도메인의 `domain`·`adapter`를 직접 import하지 않는다. 필요하면 상대 도메인의 `port/in`을 쓴다.
5. 규칙을 바꾸고 싶으면 이 문서와 `ArchitectureTest`를 같이 고치고 이유를 커밋 메시지에 적는다. 테스트만 완화하지 않는다.

### JPA 엔티티

- 도메인 모델과 JPA 엔티티를 분리한다. 엔티티는 `adapter/out/persistence`에만 두고, 포트 구현체가 도메인 객체와 변환한다.
- 엔티티는 setter를 열지 않는다. 상태 변경은 도메인 메서드로 한다.
- 연관관계는 기본 `LAZY`. 도메인 간에는 객체 참조 대신 id로 참조한다.
- 스키마는 Flyway만 바꾼다. 엔티티를 바꾸면 `src/main/resources/db/migration/V<다음 번호>__<설명>.sql`을 같은 커밋에 추가한다. 이미 커밋한 마이그레이션 파일은 고치지 않는다(운영 DB에 적용된 뒤라 체크섬 오류로 BE가 뜨지 않는다). `ddl-auto`는 `validate`라 마이그레이션을 빠뜨리면 테스트가 깨진다.
- 마이그레이션 SQL은 H2(PostgreSQL 모드)와 PostgreSQL이 모두 아는 문법으로 쓴다.

## 4. 코딩 규칙

- 요청·응답 DTO와 포트 입력·출력은 `record`로 만든다. Lombok은 쓰지 않는다.
- 생성자 주입만 쓴다(필드 `@Autowired` 금지). 컨트롤러·서비스는 필드가 `final`이다.
- 컨트롤러는 입력 검증(`@Valid`)과 변환만 한다. 비즈니스 규칙은 domain·service에 둔다.
- 엔티티를 API 응답으로 직접 내리지 않는다.
- 비즈니스 오류는 `BusinessException(ErrorCode)`으로 던지고 `GlobalExceptionHandler`가 응답으로 바꾼다. 컨트롤러에서 try-catch로 삼키지 않는다.
- 시간은 `Instant` 또는 `LocalDateTime`(KST 가정 금지, 서버 기준 UTC 저장). 예외: 마감 알림(F-06)의 D-n은 한국 날짜로 센다(2026-12-07 결정, `DeadlineAlertService.ALERT_ZONE`). AI가 주는 관심 공고 마감일도 한국 날짜다. `new Date()`·`System.currentTimeMillis()`를 비즈니스 로직에서 직접 부르지 않고 `Clock`을 주입한다(마감 알림 같은 시간 로직 테스트 때문).
- 주석은 "왜"를 적는다. 코드가 말하는 "무엇"은 적지 않는다. 주석·문서·커밋은 한국어, 식별자는 영어.
- 패키지·클래스 이름: 유스케이스 `XxxUseCase`, 포트 `XxxPort`, 서비스 `XxxService`, 컨트롤러 `XxxController`, JPA 엔티티 `XxxJpaEntity`, 어댑터 `XxxPersistenceAdapter` / `XxxHttpAdapter`.

## 5. API 규칙

- 경로 접두사 `/api`. 리소스는 복수 명사, 소문자·하이픈. 예: `GET /api/jobs/recommendations`, `POST /api/resumes/tailor`.
- 에러 응답은 항상 `{"code": "AI_SERVER_ERROR", "message": "..."}` (`ErrorResponse`). 상태 코드: 400 입력 오류, 401 미로그인, 403 권한 없음, 404 없음, 409 중복(이미 있는 닉네임 등), 502 AI 서버 실패.
- 페이지네이션이 필요한 목록은 `page`, `size` 쿼리를 쓴다.
- 인증: 로그인 사용자는 토큰에서 얻는다. 요청 본문이나 경로로 `userId`를 받아 신뢰하지 않는다.
- API를 추가·변경하면 `docs/API.md`(FE와 합의한 명세)를 같은 커밋에서 고친다.

## 6. AI 서버 연동 규칙

- AI 호출은 `ai/application/port/out/AiServerPort`로만 한다. 다른 도메인에서 `RestClient`를 직접 쓰지 않는다.
- AI 서버는 외부에 열지 않는다. BE만 `moajob.ai.base-url`(기본 `http://127.0.0.1:8000`)로 부른다.
- 타임아웃: 연결 3초, 읽기 120초. `/ai/resume`, `/ai/portfolio`, `/ai/company`는 수십 초 걸린다. 추천·준비도·텍스트 추출은 빠르다.
- 모든 AI 실패(4xx·5xx·연결 실패)는 `BusinessException(AI_SERVER_ERROR)`(502)로 바꾼다. AI의 `{"error": ...}` 메시지는 로그와 응답 message에 남긴다.
  - 예외: 사용자 입력 탓으로 AI가 400을 주는 호출(`/ai/extract-text` 읽을 수 없는 파일, `/ai/company` 공고 없는 회사, `/ai/portfolio` 읽을 수 없는 GitHub 저장소)은 `INVALID_REQUEST`(400)로 AI 문구를 그대로 전달한다. 사용자가 고칠 수 있는 문제를 서버 장애(502)로 보이지 않게 하려는 것이다. 어댑터의 `callWithUserInput`로만 한다.
- 프로필은 `AiProfile`(skills, years, desired_roles, locations, wish_companies)로 변환해서 보낸다. 변환은 `user` 도메인의 매퍼가 맡는다.
- 이력서 수정 결과의 `unverifiedSkills`가 비어 있지 않으면 응답에 그대로 전달한다(FE가 경고를 띄운다). BE가 지우거나 가공하지 않는다.
- 응답 형식(LLM 동기 대기 / 작업 id 후 조회)은 팀 결정 전이다. 결정되기 전에는 동기 호출로 구현하고, 호출부를 `application/service` 한 곳에 모아 둔다.
- AI 서버 명세 원본: `moajob_AI` 리포의 `docs/API.md`. 명세가 바뀌면 `AiServerHttpAdapter`와 테스트를 같이 고친다.

## 7. 테스트

- 도메인 규칙은 순수 단위 테스트(스프링 없이).
- 서비스는 포트를 목/페이크로 바꿔 테스트한다.
- 어댑터: 영속성은 `@DataJpaTest`, AI 연동은 `MockRestServiceServer`(예: `AiServerHttpAdapterTest`).
- 컨트롤러는 `@WebMvcTest` + 유스케이스 목.
- 외부 서비스(실제 AI 서버, 실제 Claude API)를 부르는 테스트는 만들지 않는다. 비용과 불안정성 때문이다.
- 버그를 고칠 때는 먼저 실패하는 테스트를 추가한다.

## 8. 보안·비밀

- API 키, DB 비밀번호, JWT 시크릿은 코드·`application.yml`·커밋에 넣지 않는다. 환경변수로만 주입한다(`${DB_PASSWORD}` 형식).
- `.env`, `application-local.yml`, `application-secret.yml`은 `.gitignore`에 있다. 절대 `git add -f` 하지 않는다.
- 비밀번호는 단방향 해시(BCrypt)로만 저장한다. 로그에 비밀번호·토큰·이력서 본문·개인정보를 남기지 않는다.
- 이력서·포트폴리오 본문은 개인정보다. 목록 API에서는 본문을 내리지 않고, 소유자만 조회할 수 있어야 한다.
- AI 서버 주소를 외부 설정으로 열거나 8000번 포트를 보안 그룹에서 열지 않는다.

## 9. Git 규칙

혼자 만드는 프로젝트라 브랜치·PR 절차는 두지 않는다. 목표는 하나: 버그가 나면 되돌아갈 수 있게 한다.

- `main`에서 바로 작업한다. 기능 하나가 끝나고 `./gradlew test`가 통과하면 그 상태를 커밋한다(되돌아갈 지점). 테스트가 깨진 상태로 커밋하지 않는다.
- 커밋을 GitHub(`origin/main`)에 push해 백업한다. 강제 push(`--force`)는 하지 않는다. 기록이 지워져 되돌아갈 지점이 사라진다.
- 되돌리기: 커밋 취소는 `git revert <커밋>`(기록이 남음), 커밋 전 변경 버리기는 `git restore .`, 큰 변경 전에는 `git tag before-<내용>`.
- 커밋 메시지: `<type>: <한 줄 요약>` (type: feat, fix, docs, refactor, test, chore). 기능 ID를 넣으면 좋다. 예: `feat: F-01 회원가입 유스케이스 추가`.
- 빌드 산출물(`/build/`, `/.gradle/`, `/out/`)은 커밋하지 않는다. `.gitignore`에서 `out/`처럼 앵커 없이 쓰면 `adapter/out` 패키지까지 무시되니 루트 기준(`/out/`)으로 쓴다.
- 사용자가 요청하지 않은 커밋·push는 하지 않는다.

## 10. 하지 말 것

- 기획안에 없는 기능을 임의로 추가하지 않는다. 필요해 보이면 `docs/ROADMAP.md`의 "제안"에 적고 환희에게 확인한다.
- 의존 방향을 우회하려고 `adapter` 클래스를 `application`에서 import하지 않는다.
- AI 서버의 응답 구조를 추측해서 코딩하지 않는다. `moajob_AI/docs/API.md`를 확인하거나 환희에게 묻는다.
- LLM 응답 방식처럼 `docs/ROADMAP.md`에 "미정"으로 적힌 결정을 혼자 정하지 않는다. 선택지와 추천을 정리해서 묻는다.
- 테스트가 통과하는지 확인하지 않고 "완료"라고 하지 않는다. 실행하지 못했다면 못 했다고 적는다.
