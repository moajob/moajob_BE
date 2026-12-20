# 💼 모아잡 — 개발자 취업 준비 에이전트 플랫폼

> 공고는 많은데, 나한테 맞는 공고를 찾고 거기에 맞춰 준비하는 건 여전히 혼자 해야 합니다.
> **모아잡**은 내 프로필을 바탕으로 공고를 골라 주고, 그 공고에 맞춰 이력서와 포트폴리오까지 함께 다듬어 주는 서비스입니다.

<!-- 📸 메인 화면 스크린샷: GitHub에서 이 파일을 편집할 때 이미지를 끌어다 놓으면 주소가 생깁니다.
![모아잡 메인 화면](이미지 주소)
<p><em>▲ 메인 대시보드. 맞춤 추천 공고와 희망 기업 준비도를 한 화면에서 확인합니다.</em></p>
-->

---

## 🚀 프로젝트 소개

모아잡은 **개발자 취업 준비의 처음부터 지원 직전까지**를 한 곳에서 돕는 것을 목표로 합니다.

- **나에게 맞는 공고 찾기**
  - 기술 스택 · 경력 · 희망 직무 · 희망 지역으로 공고를 추천하고 적합도를 보여줍니다.
  - 희망 기업을 등록하면 그 기업 공고를 먼저 보여줍니다.

- **공고에 맞춘 지원 준비**
  - 고른 공고에 맞춰 이력서를 수정해 주고, 무엇을 바꿨는지와 부족한 요건을 함께 알려줍니다.
  - 포트폴리오(텍스트 · GitHub 링크 · 파일)에 대한 피드백을 받습니다.
  - 희망 기업별 준비도와 준비 계획을 만들어 줍니다.

- **놓치지 않게 관리하기**
  - 관심 공고를 저장하고 지원 상태(관심 → 준비 중 → 지원 완료)를 관리합니다.
  - 마감 D-3, D-1에 알림 메일을 보내 줍니다.

---

## 👥 팀

| BE | AI | FE |
|:---:|:---:|:---:|
| <img width="110px" src="https://github.com/hwannn123.png" /> | <img width="110px" src="https://github.com/hangyeol2021.png" /> | <img width="110px" src="https://github.com/tjwnsdnjs3.png" /> |
| 김환희 | 김한결 | |
| [@hwannn123](https://github.com/hwannn123) | [@hangyeol2021](https://github.com/hangyeol2021) | [@tjwnsdnjs3](https://github.com/tjwnsdnjs3) |
| 백엔드 설계 · 구현 · 배포 | 공고 수집 · 분석, LLM | 웹 화면 |

**개발 기간:** 2026.11 ~ 2026.12

---

## 📚 기술 스택

| 분야 | 기술 |
|:---|:---|
| **Backend** | <img src="https://img.shields.io/badge/Java%2021-007396?style=for-the-badge&logo=openjdk&logoColor=white"> <img src="https://img.shields.io/badge/Spring%20Boot-6DB33F?style=for-the-badge&logo=springboot&logoColor=white"> <img src="https://img.shields.io/badge/Spring%20Security-6DB33F?style=for-the-badge&logo=springsecurity&logoColor=white"> <img src="https://img.shields.io/badge/JPA-59666C?style=for-the-badge&logo=hibernate&logoColor=white"> <img src="https://img.shields.io/badge/PostgreSQL-4169E1?style=for-the-badge&logo=postgresql&logoColor=white"> <img src="https://img.shields.io/badge/Flyway-CC0200?style=for-the-badge&logo=flyway&logoColor=white"> |
| **AI** | <img src="https://img.shields.io/badge/Python-3776AB?style=for-the-badge&logo=python&logoColor=white"> <img src="https://img.shields.io/badge/FastAPI-009688?style=for-the-badge&logo=fastapi&logoColor=white"> <img src="https://img.shields.io/badge/Claude%20API-D97757?style=for-the-badge&logo=anthropic&logoColor=white"> <img src="https://img.shields.io/badge/DynamoDB-4053D6?style=for-the-badge&logo=amazondynamodb&logoColor=white"> <img src="https://img.shields.io/badge/AWS%20Lambda-FF9900?style=for-the-badge&logo=awslambda&logoColor=white"> |
| **Frontend** | <img src="https://img.shields.io/badge/React-61DAFB?style=for-the-badge&logo=react&logoColor=black"> <img src="https://img.shields.io/badge/TypeScript-3178C6?style=for-the-badge&logo=typescript&logoColor=white"> |
| **Infra** | <img src="https://img.shields.io/badge/AWS%20EC2-FF9900?style=for-the-badge&logo=amazonec2&logoColor=white"> <img src="https://img.shields.io/badge/AWS%20SES-DD344C?style=for-the-badge&logo=amazonwebservices&logoColor=white"> <img src="https://img.shields.io/badge/Docker%20Compose-2496ED?style=for-the-badge&logo=docker&logoColor=white"> <img src="https://img.shields.io/badge/Nginx-009639?style=for-the-badge&logo=nginx&logoColor=white"> |

---

## 💻 주요 기능

| 기능 | 설명 |
|:---|:---|
| 🔐 **회원 · 내 정보** | 회원가입 · 로그인(JWT). 기술 스택 · 경력 · 희망 직무 · 희망 지역 프로필. 이력서 파일을 올리면 텍스트로 추출해 저장 |
| 🎯 **맞춤 공고 추천** | 프로필로 공고를 추천하고 적합도 표시. 희망 기업 공고 우선. 추천과 준비도를 모은 메인 대시보드 |
| 📝 **공고 맞춤 이력서 수정** | 공고 요건에 맞춰 이력서를 고쳐 주고, 바뀐 부분 · 부족한 요건 · 확인되지 않은 기술을 함께 보여줌 |
| 🗂️ **포트폴리오 피드백** | 텍스트 · GitHub 저장소 · 파일로 포트폴리오를 받아 목표 공고 기준으로 피드백 |
| 🏢 **희망 기업 준비** | 희망 기업(최대 10개)별 준비도와 내 이력서 · 포트폴리오를 반영한 준비 계획 |
| ⭐ **관심 공고 관리** | 공고 저장 · 삭제, 지원 상태 관리 |
| ⏰ **마감 임박 알림** | 매일 오전 9시, D-3 · D-1 공고를 회원당 메일 한 통으로 묶어 발송. 지원 완료 · 상시 채용은 제외, 중복 발송 방지 |

<!-- 📸 기능 화면: 아래처럼 3칸 표에 스크린샷을 넣으면 보기 좋습니다.
| 맞춤 추천 | 이력서 수정 | 포트폴리오 피드백 |
|:--:|:--:|:--:|
| ![](이미지) | ![](이미지) | ![](이미지) |
-->

---

## 🧰 아키텍처

```mermaid
flowchart LR
    U[사용자] -->|80| N[Nginx]
    N -->|/| FE[React 정적 파일]
    N -->|/api| BE[Spring Boot BE]
    BE --> DB[(PostgreSQL)]
    BE -->|내부 HTTP| AI[FastAPI AI 서버]
    AI --> C[Claude API]
    AI --> D[(DynamoDB 공고)]
    L[수집기 Lambda] -->|매일 03시| D
```

- EC2 한 대에서 Docker Compose로 Nginx · BE · AI · PostgreSQL을 띄웁니다. 밖으로 여는 포트는 **Nginx 80번 하나**입니다.
- FE와 BE를 같은 주소로 내보내 CORS 설정이 필요 없습니다.
- 백엔드는 **헥사고날(포트 · 어댑터) 구조**입니다. 7개 도메인이 같은 패키지 틀을 쓰고, 의존 방향은 **ArchUnit 테스트가 빌드마다 검사**합니다. 자세한 내용은 [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md)에 있습니다.

---

## 💡 백엔드에서 고민한 점

| 고민 | 선택 |
|:---|:---|
| LLM 응답 방식(동기 / 작업 id)이 아직 미정 | AI 호출을 `AiServerPort` 하나로 모으고, 구현은 어댑터에만 둠. 방식이 바뀌어도 어댑터만 고치면 됨 |
| 사용자 잘못이 서버 장애처럼 보이는 문제 | AI 실패는 `502`로 바꾸되, 읽을 수 없는 파일처럼 **사용자가 고칠 수 있는 문제는 `400`** 으로 AI 문구를 그대로 전달 |
| 테스트 DB와 운영 DB 스키마가 어긋날 위험 | Flyway + `ddl-auto: validate`. 테스트도 H2 PostgreSQL 모드에서 같은 마이그레이션을 돌림 |
| 날짜에 따라 결과가 바뀌는 알림 로직 테스트 | `Clock`을 주입해 원하는 날짜로 고정해서 테스트 |

---

## 🔧 트러블슈팅

<details>
<summary><b>운영에서만 AI 요청 본문이 사라지는 문제</b> — HTTP/2 업그레이드</summary>
<br>

- **상황:** 배포 후 대시보드가 502. AI 서버는 `400 Field required`를 돌려줬고, 요청 본문이 통째로 비어 있었습니다.
- **원인:** JDK `HttpClient`는 기본으로 HTTP/2를 시도해 `Upgrade: h2c`를 보냅니다. AI 서버(uvicorn)는 이 업그레이드 요청의 본문을 버렸습니다. `MockRestServiceServer`는 실제 네트워크를 타지 않아 테스트에서 잡히지 않았습니다.
- **해결:** 실제 소켓으로 헤더와 본문을 확인하는 테스트를 **먼저 작성해 실패를 재현**한 뒤, HTTP/1.1로 고정했습니다.
- **배운 점:** 외부 연동은 Mock 테스트만으로 부족하고, 실제 소켓을 쓰는 테스트가 따로 필요합니다.

</details>

<details>
<summary><b>컨테이너 안에서 AWS 리전을 못 찾는 문제</b> — boto3 환경변수</summary>
<br>

- **상황:** AI 컨테이너가 `NoRegionError`로 500.
- **원인:** `AWS_REGION`을 넘겼지만 boto3는 `AWS_DEFAULT_REGION`을 읽습니다.
- **해결:** Compose에서 두 이름으로 모두 넘기고, 컨테이너가 EC2 IAM 역할을 받도록 메타데이터 hop limit을 2로 올렸습니다.

</details>

---

## 📎 링크

| 저장소 | 설명 |
|:---|:---|
| **moajob_BE** (이 저장소) | 백엔드 |
| [moajob_AI](https://github.com/moajob/moajob_AI) | AI 서버 · 공고 수집기 |
| [moajob_FE](https://github.com/moajob/moajob_FE) | 프론트엔드 |

문서: [아키텍처](docs/ARCHITECTURE.md) · [API 명세](docs/API.md) · [배포](docs/DEPLOY.md) · [메일(SES)](docs/SES.md) · [작업 목록](docs/ROADMAP.md) · [작업 규칙](CLAUDE.md)

<details>
<summary><b>⚙️ 로컬 실행 방법</b></summary>
<br>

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

</details>
