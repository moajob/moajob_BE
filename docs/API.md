# BE API 명세

FE(moajob_FE)와 맞추는 명세. API를 추가·변경하면 같은 커밋에서 이 문서를 고친다.
모든 경로와 상태 코드는 코드·테스트와 대조했다(2026-12-07).

## FE 연결 방법

배포에서는 FE와 BE가 **같은 주소**로 나간다. EC2의 nginx가 `/`에는 FE 빌드 파일(`dist`)을, `/api/`는 BE로 넘긴다(`docs/DEPLOY.md`).
그래서 FE는 API를 **`/api/...` 상대 경로**로 부르고, CORS 설정은 없다.

### 주소 설정 (moajob_FE, 2026-12-07 `feature/job-detail` 기준 확인)

| 파일 | 지금 | 바꿀 값 | 이유 |
|---|---|---|---|
| `.env.production` | `VITE_API_URL=` | 그대로(빈 값) | 같은 주소라 상대 경로면 된다 |
| `.env.development` | `VITE_API_URL=http://localhost:8080` | `VITE_API_URL=` (빈 값) | 5173 → 8080은 다른 출처라 브라우저가 CORS로 막는다. 아래 Vite 프록시를 쓴다 |
| `vite.config.ts` | | `server.proxy` 추가 (아래) | 개발 때도 배포와 같은 상대 경로로 부르게 |
| `src/api/client.ts` | `timeout: 60_000` | `timeout: 130_000` | 이력서 수정·포트폴리오 피드백·준비 계획은 최대 120초 |
| `src/api/*.ts` 경로 | `/recommendations`, `/jobs/{id}`, `/dashboard` | `/api/...` (아래 표) | 지금 경로는 AI 서버(Lambda) 것이다. FE는 BE만 부른다. 응답 필드는 `dto.ts`와 같다 |

```ts
// vite.config.ts: 개발 서버(5173)가 /api 요청을 로컬 BE(8080)로 넘긴다
export default defineConfig({
  // ...기존 설정
  server: {
    proxy: { '/api': 'http://localhost:8080' },
  },
})
```

로컬에서 BE 띄우기: moajob_BE에서 `JWT_SECRET=아무거나32자이상의문자열을넣는다0123456789 ./gradlew bootRun` (DB는 메모리라 재시작하면 비워진다).
AI 서버가 없으면 AI를 부르는 API(추천, 이력서 수정 등)는 `502 AI_SERVER_ERROR`가 온다. 회원가입·로그인·프로필·관심 공고 목록·알림 설정은 AI 없이 된다.

### FE 경로 → BE API

| FE 지금 | BE | 비고 |
|---|---|---|
| `GET /recommendations` | `GET /api/jobs/recommendations` | 로그인 필요. 응답 필드는 `RecommendationDto`에 맞췄다 |
| `GET /jobs/{id}` | `GET /api/jobs/{id}` | 로그인 필요. `JobDetailDto`에 맞췄다. **`fitScore`가 `null`일 수 있다**(아래 F-02) |
| `GET /dashboard` | `GET /api/dashboard` | 로그인 필요. `DashboardDto`에 맞췄다 |

### 로그인과 토큰

1. `POST /api/auth/login` → 응답의 `accessToken`을 `localStorage.accessToken`에 저장한다(지금 `client.ts`가 이 이름으로 꺼내 쓴다).
2. 이후 요청은 `client.ts` 인터셉터가 `Authorization: Bearer ...`를 붙인다.
3. **401 처리**: 응답 `code`가 `UNAUTHORIZED`면 토큰을 지우고 `/login`으로 보낸다. `INVALID_CREDENTIALS`(로그인 실패)는 로그인 화면에 문구만 보여 준다. 리프레시 토큰은 없다(7일 뒤 다시 로그인).

### FE에 꼭 있어야 하는 화면 주소

마감 알림 메일(F-06)의 버튼이 아래 주소로 연결된다. 메일은 이미 이 주소로 나간다.

| 주소 | 화면 | 지금 FE |
|---|---|---|
| `/resumes/tailor?jobId={encodeURIComponent(jobId)}` | 그 공고로 이력서 수정 시작 | **없음.** 지금은 `/resumes/:id`(id=`tailor`)로 잡힌다. `/resumes/tailor` 라우트를 따로 추가한다(정적 경로가 `:id`보다 우선) |
| `/settings/notifications` | 알림 설정 | 있음(자리만) |

주소를 바꾸고 싶으면 BE에 알려 준다(메일 내용도 같이 바꿔야 한다).

## 한눈에 보기

| 기능 | 메서드 · 경로 | 인증 | 오래 걸림 |
|---|---|---|---|
| F-01 회원가입 | `POST /api/users` | 불필요 | |
| F-01 로그인 | `POST /api/auth/login` | 불필요 | |
| F-01 내 정보 | `GET /api/users/me` | 필요 | |
| F-01 내 프로필 | `GET`·`PUT /api/users/me/profile` | 필요 | |
| F-01 내 이력서 파일 | `PUT`·`GET`·`DELETE /api/resumes/me` | 필요 | |
| F-03 맞춤 공고 추천 | `GET /api/jobs/recommendations` | 필요 | |
| F-02 공고 상세 | `GET /api/jobs/{jobId}` | 필요 | |
| 메인 대시보드 | `GET /api/dashboard` | 필요 | |
| F-04 이력서 수정 | `POST /api/resumes/tailorings` | 필요 | 수십 초 |
| F-04 이력서 수정 기록 | `GET /api/resumes/tailorings`, `GET /api/resumes/tailorings/{id}` | 필요 | |
| F-05 내 포트폴리오 파일 | `PUT`·`GET`·`DELETE /api/portfolios/me` | 필요 | |
| F-05 포트폴리오 피드백 | `POST /api/portfolios/reviews` | 필요 | 수십 초 |
| F-05 피드백 기록 | `GET /api/portfolios/reviews`, `GET /api/portfolios/reviews/{id}` | 필요 | |
| F-06 마감 알림 설정 | `GET`·`PUT /api/notifications/settings` | 필요 | |
| F-07 희망 기업 | `GET`·`PUT /api/companies/wishes` | 필요 | |
| F-07 준비도 | `GET /api/companies/readiness` | 필요 | |
| F-07 준비 계획 | `POST /api/companies/plans` | 필요 | 20~40초 |
| F-07 준비 계획 기록 | `GET /api/companies/plans`, `GET /api/companies/plans/{id}` | 필요 | |
| F-08 관심 공고 | `PUT`·`PATCH`·`DELETE /api/interests/{jobId}`, `GET /api/interests` | 필요 | |

## 공통

### 요청·응답

- 경로 접두사: `/api`. 본문: `application/json` (UTF-8). 파일 업로드만 `multipart/form-data`
- 요청 본문에 명세에 없는 필드가 있어도 무시한다(오류 아님)
- 응답의 값이 없는 필드는 빠지지 않고 `null`로 온다

### 인증

- 로그인으로 받은 토큰을 헤더에 넣는다. `Authorization: Bearer <accessToken>`
- 회원가입·로그인 말고는 모두 토큰이 있어야 한다. 없거나 틀리거나 만료되면 `401 UNAUTHORIZED`
- 토큰은 7일 동안 유효하고 리프레시 토큰은 없다. 401을 받으면 로그인 화면으로 보낸다
- 회원 id는 토큰에서만 읽는다. 다른 사람의 기록(이력서 수정, 피드백, 준비 계획)을 id로 요청하면 `403`이 아니라 `404`가 온다(있는지도 알려 주지 않는다)

### 날짜·시각

| 모양 | 예 | 쓰는 곳 |
|---|---|---|
| 시각(UTC, ISO-8601) | `"2026-12-14T00:00:00Z"` | 대부분(`createdAt`, `expiresAt`, 추천의 `deadline` 등). 화면에는 한국 시간으로 바꿔 보여 준다 |
| 날짜(한국 날짜) | `"2026-12-20"` | 관심 공고의 `deadline`만. 시각 정보가 없는 날짜다 |

### 목록(페이지)

목록 API는 쿼리 `page`(0부터, 기본 0)와 `size`(1~100, 기본 20)를 받고 아래 모양으로 준다. 최신순이다.

```json
{ "items": [], "page": 0, "size": 20, "totalElements": 0 }
```

### 오래 걸리는 요청

이력서 수정, 포트폴리오 피드백, 준비 계획은 AI(Claude)를 불러 **수십 초, 최대 120초** 걸린다. 로딩 화면을 띄우고 FE 요청 타임아웃을 120초 이상으로 둔다.
같은 버튼을 여러 번 누르지 않게 요청 중에는 버튼을 막는다(누를 때마다 AI 비용이 든다).

### 파일 업로드

`/api/resumes/me`, `/api/portfolios/me`. 필드 이름 `file`, PDF·Word(.docx)·한글(.hwp)·.txt·.md, **10MB 이하**.

```js
const form = new FormData();
form.append("file", file);
fetch("/api/resumes/me", { method: "PUT", body: form, headers: { Authorization: `Bearer ${token}` } });
// Content-Type은 직접 넣지 않는다. 브라우저가 boundary까지 붙여 준다.
```

### 에러

에러 응답은 항상 아래 모양이다. FE는 `code`로 분기하고, 사용자에게는 `message`를 보여 줘도 된다.

```json
{ "code": "INVALID_REQUEST", "message": "years: 50 이하여야 합니다" }
```

| 상태 | code | 언제 |
|---|---|---|
| 400 | `INVALID_REQUEST` | 입력 오류. 검증 오류면 `message`가 `"필드: 이유"` 모양(첫 번째로 걸린 것 하나). JSON이 깨졌으면 일반 문구 |
| 401 | `UNAUTHORIZED` | 토큰 없음, 틀림, 만료 |
| 401 | `INVALID_CREDENTIALS` | 로그인 실패(닉네임·비밀번호 중 어느 쪽이 틀렸는지는 알려 주지 않음) |
| 404 | `NOT_FOUND` | 대상 없음, 남의 기록, 없는 경로 |
| 405 | `INVALID_REQUEST` | 경로는 있지만 지원하지 않는 메서드 |
| 409 | `DUPLICATE_NICKNAME` | 이미 쓰는 닉네임으로 가입 |
| 415 | `INVALID_REQUEST` | 본문 형식이 틀림(예: 파일 업로드를 JSON으로 보냄) |
| 500 | `INTERNAL_ERROR` | 서버 오류 |
| 502 | `AI_SERVER_ERROR` | AI 서버 호출 실패(AI 장애, 시간 초과) |

- `403 FORBIDDEN`은 지금 쓰는 곳이 없다(남의 기록은 404).
- 경로의 `{id}`가 숫자가 아니면 `400`
- AI가 처리할 수 없는 사용자 입력(읽을 수 없는 파일, 공고 없는 회사, 비공개 GitHub 저장소)은 `502`가 아니라 `400`이고, `message`에 AI의 안내 문구가 그대로 온다. **사용자에게 그대로 보여 주면 된다.**

## F-01 회원

### 회원가입 `POST /api/users`

인증 불필요.

요청

```json
{ "nickname": "환희", "password": "password1!" }
```

| 필드 | 규칙 |
|---|---|
| `nickname` | 필수, 2~20자, 중복 불가 |
| `password` | 필수, 8~64자, 공백 없는 영문·숫자·특수문자(ASCII) |

응답 `201 Created`

```json
{ "id": 1, "nickname": "환희" }
```

에러: `400 INVALID_REQUEST`, `409 DUPLICATE_NICKNAME`

### 로그인 `POST /api/auth/login`

인증 불필요.

요청

```json
{ "nickname": "환희", "password": "password1!" }
```

두 필드 모두 비어 있으면 안 된다. 가입 때의 길이·문자 규칙은 다시 검사하지 않는다.

응답 `200 OK`

```json
{ "accessToken": "eyJhbGciOiJIUzI1NiJ9...", "tokenType": "Bearer", "expiresAt": "2026-12-14T00:00:00Z" }
```

에러: `400 INVALID_REQUEST`, `401 INVALID_CREDENTIALS`

### 내 정보 `GET /api/users/me`

응답 `200 OK`

```json
{ "id": 1, "nickname": "환희" }
```

에러: `401 UNAUTHORIZED`, `404 NOT_FOUND`(토큰은 유효하지만 회원이 없어진 경우)

### 내 프로필 `GET /api/users/me/profile`, `PUT /api/users/me/profile`

맞춤 공고 추천(F-03), 이력서 수정(F-04), 준비도·준비 계획(F-07)에 쓰인다. 요청과 응답이 같은 모양이다.
`PUT`은 통째로 바꾼다. 네 필드를 모두 보내야 하고, 빈 목록은 빈 대로 저장된다. 처음 가입하면 모두 비어 있다.

```json
{ "skills": ["Java", "Spring Boot"], "years": 1, "desiredRoles": ["백엔드"], "locations": ["서울", "경기"] }
```

| 필드 | 규칙 |
|---|---|
| `skills` | 기술 스택. 최대 30개, 항목당 1~50자 |
| `years` | 경력 연수 0~50. 신입은 0 |
| `desiredRoles` | 희망 직무. 최대 30개, 항목당 1~50자 |
| `locations` | 희망 지역. 최대 30개, 항목당 1~50자 |

- 서버가 앞뒤 공백을 지우고, 대소문자만 다른 중복(`"java"`, `"Java"`)은 처음 것 하나만 남긴다. 응답에 정리된 값이 온다.
- 기술 표기가 달라도(`react`, `리액트`) AI가 맞춰 비교하므로 FE에서 표기를 통일할 필요는 없다.

에러: `400 INVALID_REQUEST`, `401 UNAUTHORIZED`

### 내 이력서 파일 올리기 `PUT /api/resumes/me`

이력서 파일을 올리면 서버가 글을 뽑아 "내 이력서"로 저장한다. 회원당 하나이고, 다시 올리면 바꿔 끼운다. 원본 파일은 저장하지 않는다.

요청: 파일 업로드(공통 규칙 참고).

응답 `200 OK` (`GET /api/resumes/me`도 같은 모양)

```json
{ "filename": "이력서.pdf", "text": "뽑은 글", "chars": 17, "truncated": false, "uploadedAt": "2026-12-07T10:35:38Z" }
```

- `truncated`가 `true`면 30,000자에서 잘렸다는 뜻이다. 안내를 띄운다.
- 사용자에게 `text`를 보여 주고 고칠 수 있게 하려면, 고친 글을 이력서 수정 요청의 `resumeText`로 보내면 된다.

에러: `400 INVALID_REQUEST`(파일 없음, 빈 파일, 10MB 초과, 지원하지 않는 형식, 스캔한 이미지 PDF, 암호 걸린 파일. **`message`를 그대로 사용자에게 보여 주면 된다**), `401`, `502 AI_SERVER_ERROR`

### 내 이력서 조회·삭제 `GET /api/resumes/me`, `DELETE /api/resumes/me`

올린 적이 없으면 `GET`은 `404 NOT_FOUND`. `DELETE`는 `204 No Content`이고, 없어도 `204`다.

## F-03 공고

### 맞춤 공고 추천 `GET /api/jobs/recommendations`

로그인 회원의 프로필로 AI 서버가 고른 공고를 적합도 높은 순으로 준다. 희망 기업 공고가 위로 온다.
필드 이름은 FE `src/api/dto.ts`의 `RecommendationDto`·`JobDto`에 맞췄다.

쿼리

| 이름 | 기본값 | 규칙 |
|---|---|---|
| `limit` | 20 | 1~100 |

응답 `200 OK`

```json
{
  "baseDate": "2026-12-07T10:23:02Z",
  "jobs": [
    {
      "id": "jumpit#55644284",
      "company": "당근",
      "title": "백엔드 개발자",
      "fitScore": 90,
      "matchedSkills": ["Java"],
      "missingSkills": ["Kotlin"],
      "location": "서울",
      "career": "신입",
      "deadline": "2026-12-14T10:09:16Z",
      "source": "점핏",
      "sourceUrl": "https://jumpit.example/55644284",
      "wishCompany": true,
      "saved": false
    }
  ]
}
```

| 필드 | 설명 |
|---|---|
| `baseDate` | 추천을 계산한 시각(UTC). 공고는 AI 쪽에서 하루 한 번 03:00(한국)에 새로 모은다 |
| `id` | 문자열. `#`이 들어 있으니 주소에 넣을 때 인코딩한다(`%23`) |
| `fitScore` | 0~100 적합도 |
| `deadline` | 마감 시각(UTC). `null`이면 상시 채용 |
| `source` | 출처 표시 이름(예: `점핏`, `쿠팡 채용페이지`) |
| `sourceUrl` | 원문 주소. 링크로 열 수 없는 값이면 `null` |
| `wishCompany` | 희망 기업 공고면 `true` |
| `saved` | 내가 관심 공고로 저장했으면 `true` |

- 적합도는 내 프로필(`/api/users/me/profile`) 기준이다. 프로필이 비어 있으면 낮게 나온다.

에러: `400 INVALID_REQUEST`(limit 범위·형식), `401 UNAUTHORIZED`, `502 AI_SERVER_ERROR`

### 공고 상세 `GET /api/jobs/{jobId}`

공고 본문과 **이 회원 기준** 적합도를 함께 준다. 필드 이름은 FE `dto.ts`의 `JobDetailDto`에 맞췄다.
공고 id에 `#`이 있으므로 `encodeURIComponent(jobId)`로 넣는다. 예: `/api/jobs/jumpit%2355644284`

응답 `200 OK`

```json
{
  "id": "jumpit#55644284", "company": "당근", "title": "백엔드 개발자",
  "fitScore": 85, "matchedSkills": ["Java"], "missingSkills": ["Kotlin"],
  "location": "서울", "career": "신입", "deadline": "2026-12-20",
  "source": "점핏", "sourceUrl": "https://jumpit.example/55644284",
  "wishCompany": true, "saved": false,
  "jobType": "정규직", "education": "", "salary": "",
  "skills": ["Java", "Spring"], "description": "공고 본문", "requirements": ["Spring 경험"], "preferred": [],
  "postedAt": "2026-12-01", "collectedAt": "2026-12-07"
}
```

| 필드 | 설명 |
|---|---|
| `fitScore`, `matchedSkills`, `missingSkills`, `wishCompany` | 맞춤 추천 목록과 같은 값이다. **마감된 공고 등 추천 범위 밖이면 `fitScore: null`, 기술 목록은 빈 배열, `wishCompany: false`.** 적합도 자리를 비우거나 "-"로 보여 준다 |
| `deadline`, `postedAt`, `collectedAt` | **날짜**(`YYYY-MM-DD`, 한국 날짜). 추천 목록의 `deadline`(UTC 시각)과 형식이 다르다. `deadline: null`이면 상시 채용 |
| `description` | 본문. 목록만 주는 출처(점핏 등)는 빈 문자열 |
| `jobType`, `education`, `salary` | 없으면 빈 문자열 |
| `saved` | 관심 공고로 저장했으면 `true` |

에러: `400 INVALID_REQUEST`(id 200자 초과), `401`, `404 NOT_FOUND`(없는 공고), `502 AI_SERVER_ERROR`

## 메인 대시보드

### 대시보드 `GET /api/dashboard`

메인 화면(FE A23) 카드를 한 번에 준다. 필드 이름은 FE `dto.ts`의 `DashboardDto`에 맞췄다. 빠르다(AI의 추천·준비도만 부르고 Claude는 부르지 않는다).

```json
{
  "userName": "환희",
  "newJobCount": 3,
  "todayJobs": [ /* 추천 목록의 jobs와 같은 모양 */ ],
  "closingJobs": [ /* 같은 모양 */ ],
  "targetCompanies": [{ "id": "당근", "name": "당근", "newPostings": 2, "readiness": 64 }]
}
```

| 필드 | 설명 |
|---|---|
| `userName` | 닉네임 |
| `todayJobs` | 맞춤 추천 상위 4개(적합도 순, 희망 기업 우선) |
| `closingJobs` | 맞춤 추천 상위 100개 중 **7일 안에 마감**되는 공고, 마감 가까운 순 최대 4개. 관심 공고 마감은 `/api/interests`로 본다 |
| `newJobCount` | 맞춤 추천 상위 100개 중 최근 24시간 안에 새로 수집된 공고 수 |
| `targetCompanies` | 희망 기업(우선순위 순). `id`는 회사 이름과 같다(따로 id가 없다). `newPostings`는 최근 7일 공고 수, `readiness`는 0~100. 희망 기업이 없으면 `[]` |

에러: `401`, `502 AI_SERVER_ERROR`

## F-04 이력서 수정

이력서는 개인정보다. 요청에 보낸 이력서 원문은 저장하지 않고 수정 결과만 저장한다. 본인 기록만 볼 수 있다.

### 이력서 수정 요청 `POST /api/resumes/tailorings`

오래 걸리는 요청이다(공통 규칙 참고).
적합도를 높이려면 내 프로필(`/api/users/me/profile`)을 먼저 채우는 것이 좋다.

요청

```json
{ "jobId": "jumpit#55644284", "resumeText": "이력서 본문 (텍스트 또는 마크다운)" }
```

| 필드 | 규칙 |
|---|---|
| `jobId` | 필수. 추천 응답의 `id` 그대로 |
| `resumeText` | 선택, 30,000자 이하. **빼거나 비우면 올려 둔 내 이력서(`/api/resumes/me`)를 쓴다.** 둘 다 없으면 `400` |

응답 `201 Created`

```json
{
  "id": 1,
  "jobId": "jumpit#55644284",
  "jobTitle": "백엔드 개발자",
  "company": "당근",
  "tailoredResume": "# 환희\n- Spring Boot로 회원 API 구현",
  "changes": [{ "section": "프로젝트", "before": "회원 기능 개발", "after": "Spring Boot로 회원 API 구현", "reason": "공고 요구 기술 강조" }],
  "emphasizedSkills": ["Spring"],
  "missingRequirements": ["Kubernetes"],
  "unverifiedSkills": [],
  "createdAt": "2026-12-07T10:30:35Z"
}
```

- `tailoredResume`: 수정된 이력서(마크다운)
- `changes`: 고친 부분별 원문(`before`)·수정문(`after`)·이유
- `missingRequirements`: 공고 요구 사항 중 이력서에 없는 것
- `unverifiedSkills`: **비어 있지 않으면 경고를 띄운다.** 이력서·프로필에 없던 기술이 결과에 들어갔다는 뜻이다. BE는 이 값을 고치지 않고 그대로 준다.

에러: `400 INVALID_REQUEST`(공고 id 없음, 30,000자 초과, 이력서 글도 저장본도 없음), `401`, `404 NOT_FOUND`(없는 공고), `502 AI_SERVER_ERROR`

### 내 이력서 수정 기록 `GET /api/resumes/tailorings?page=0&size=20`

목록(공통 규칙). **목록에는 이력서 본문(`tailoredResume`, `changes` 등)이 없다.**

```json
{
  "items": [{ "id": 1, "jobId": "jumpit#55644284", "jobTitle": "백엔드 개발자", "company": "당근", "createdAt": "2026-12-07T10:30:35Z" }],
  "page": 0, "size": 20, "totalElements": 1
}
```

### 이력서 수정 기록 상세 `GET /api/resumes/tailorings/{id}`

응답은 수정 요청의 응답과 같다. 없거나 **다른 사람의 기록이면 `404 NOT_FOUND`**(있는지도 알려 주지 않는다).

## F-05 포트폴리오 피드백

포트폴리오 글과 피드백은 개인정보로 다룬다. 본인 것만 볼 수 있고, 목록에는 근거·제안이 없다.

### 내 포트폴리오 올리기·조회·삭제 `PUT|GET|DELETE /api/portfolios/me`

내 이력서 파일(`/api/resumes/me`)과 같다(파일 업로드 공통 규칙). 회원당 하나이고 다시 올리면 교체된다. 원본 파일은 저장하지 않는다.
올려 두면 포트폴리오 피드백과 희망 기업 준비 계획(`/api/companies/plans`)에 자동으로 쓰인다.

응답: `{ "filename", "text", "chars", "truncated", "uploadedAt" }`. 에러는 내 이력서와 같다.

### 포트폴리오 피드백 요청 `POST /api/portfolios/reviews`

오래 걸리는 요청이다(공통 규칙 참고).

```json
{ "portfolioText": "(선택) 본문", "portfolioUrl": "(선택) https://github.com/아이디/저장소", "jobId": "(선택) jumpit#55644284" }
```

| 필드 | 규칙 |
|---|---|
| `portfolioText` | 선택, 30,000자 이하 |
| `portfolioUrl` | 선택. **공개 GitHub 주소만**(`https://github.com/아이디/저장소`, `https://github.com/아이디`면 프로필 README). 노션 등은 텍스트로 내보내 `portfolioText`나 파일로 올린다 |
| `jobId` | 선택. 주면 그 공고 기준으로 평가한다 |

- `portfolioText`·`portfolioUrl`이 **둘 다 비면 올려 둔 내 포트폴리오를 쓴다.** 그것도 없으면 `400`.
- 둘 다 주면 AI가 합쳐서 본다.

응답 `201 Created`

```json
{
  "id": 1, "jobId": null, "jobTitle": null, "company": null, "source": "me/app",
  "scores": {
    "projectDescription": { "score": 4, "evidence": "근거" },
    "techRationale": { "score": 3, "evidence": "근거" },
    "problemSolving": { "score": 2, "evidence": "근거" },
    "documentation": { "score": 4, "evidence": "근거" }
  },
  "averageScore": 3.3,
  "strengths": ["..."], "improvements": ["..."],
  "suggestions": [{ "target": "고칠 부분", "suggestion": "이렇게" }],
  "createdAt": "2026-12-07T10:53:24Z"
}
```

- 점수는 1~5. 항목: 프로젝트 설명, 기술 선택 근거, 문제 해결 경험, 문서화 수준. `averageScore`는 네 항목 평균(소수 첫째 자리)
- `source`: GitHub 주소로 읽었으면 `"아이디/저장소"`, 아니면 `null`

에러: `400 INVALID_REQUEST`(GitHub가 아닌 주소, 비공개·없는 저장소, README 없음 — `message`를 그대로 보여 주면 된다), `401`, `404 NOT_FOUND`(없는 공고), `502 AI_SERVER_ERROR`

### 피드백 기록 `GET /api/portfolios/reviews?page=0&size=20`, `GET /api/portfolios/reviews/{id}`

목록(공통 규칙). 목록 항목은 `id, jobTitle, company, source, averageScore, createdAt`만 있다. 상세는 요청 응답과 같다. 없거나 남의 것이면 `404`.

## F-06 마감 알림

매일 오전 9시(한국 시간, 공고 수집 03:00 이후)에 알림을 켠 회원에게 **메일 한 통**으로 마감 임박 공고를 보낸다. FE가 부를 API는 설정뿐이다.

- 대상: 관심 공고 중 지원 완료(`APPLIED`)가 아닌 것 + 맞춤 추천 공고 상위 20개 중 관심 공고로 저장하지 않은 것. 상시 채용은 제외
- D-n은 **한국 날짜 기준**이다. 0은 마감 당일
- 같은 공고의 같은 D-n 알림은 한 번만 보낸다

### 알림 설정 `GET /api/notifications/settings`, `PUT /api/notifications/settings`

요청과 응답이 같은 모양이다. 설정한 적이 없으면 `GET`은 기본값(`email: null, enabled: false, daysBefore: [3, 1]`)을 준다.

```json
{ "email": "me@example.com", "enabled": true, "daysBefore": [3, 1] }
```

| 필드 | 규칙 |
|---|---|
| `email` | 알림 받을 주소. 254자 이하. **켜려면 필수**. 회원 정보와 별개로 알림에만 쓴다 |
| `enabled` | 필수 |
| `daysBefore` | 필수. 1~5개, 각 0~14. 응답은 큰 수부터 정렬·중복 제거된다 |

에러: `400 INVALID_REQUEST`(메일 없이 켜기, 메일 형식, D-n 범위), `401`

메일 안 링크(FE 확인 필요): 이력서 수정 `{FE}/resumes/tailor?jobId={encodeURIComponent(jobId)}`, 설정 `{FE}/settings/notifications`

## F-07 희망 기업

희망 기업은 맞춤 공고 추천에도 쓰인다(희망 기업 공고가 위로 오고 `wishCompany: true`).

### 희망 기업 목록 `GET /api/companies/wishes`, `PUT /api/companies/wishes`

`PUT`은 목록을 통째로 바꾼다. **적은 순서가 우선순위**다. 빈 배열이면 모두 지운다. 요청과 응답이 같은 모양이다.

```json
{ "companies": ["당근", "토스"] }
```

- 최대 10개, 이름 1~50자. 서버가 앞뒤 공백을 지우고 대소문자만 다른 중복은 처음 것만 남긴다. 응답에 정리된 값이 온다.
- 회사 이름은 공고의 회사 이름과 비교된다. "(주)"와 띄어쓰기는 무시하고, 이름이 포함되면 같은 회사로 본다(예: "쿠팡" → "쿠팡로지스틱스서비스").

에러: `400 INVALID_REQUEST`, `401`

### 희망 기업 준비도 `GET /api/companies/readiness`

대시보드 카드용. 빠르다(1초 안쪽). 희망 기업이 없으면 `{"companies": []}`.

```json
{
  "companies": [{
    "company": "당근", "postingCount": 12, "openPostings": 9, "newPostings": 2, "readiness": 64,
    "topSkills": [{ "name": "AWS", "count": 8, "ratio": 0.67, "have": true }],
    "missingSkills": ["Kotlin"],
    "sampleJobs": [{ "id": "gh#daangn#123", "title": "백엔드 개발자", "url": "https://..." }]
  }]
}
```

- `readiness`: 0~100. 그 회사 공고에서 자주 요구하는 기술(상위 10개)을 요구 빈도로 가중해 내가 가진 비율
- `postingCount` 수집한 공고 수, `openPostings` 마감 안 된 공고 수, `newPostings` 최근 7일 공고 수. 공고가 없는 회사는 모두 0
- `topSkills[].ratio`: 그 회사 공고 중 이 기술을 요구한 비율(0~1), `have`: 내 프로필에 있는지
- `sampleJobs[].url`은 링크로 열 수 없는 값이면 `null`

에러: `401`, `502 AI_SERVER_ERROR`

### 준비 계획 만들기 `POST /api/companies/plans`

오래 걸리는 요청이다(20~40초, 공통 규칙 참고).
내 프로필을 쓰고, 올려 둔 내 이력서(`/api/resumes/me`)·포트폴리오(`/api/portfolios/me`)가 있으면 자동으로 함께 보낸다. 희망 기업 목록에 없는 회사도 된다.

```json
{ "company": "당근" }
```

응답 `201 Created`

```json
{
  "id": 1, "company": "당근", "readiness": 64,
  "topSkills": [{ "name": "AWS", "count": 8, "ratio": 0.67, "have": true }],
  "missingSkills": ["Kotlin"],
  "plan": {
    "summary": "한 문단 요약",
    "gaps": [{ "skill": "Kotlin", "why": "백엔드 공고 대부분에서 요구", "priority": "high" }],
    "learningPlan": [{ "title": "Kotlin + Spring 기초", "detail": "...", "weeks": 2 }],
    "projectIdeas": ["..."], "resumeTips": ["..."], "portfolioTips": ["..."]
  },
  "createdAt": "2026-12-07T10:48:00Z"
}
```

- `gaps[].priority`: `high` / `medium` / `low`

에러: `400 INVALID_REQUEST`(빈 이름, **그 회사 공고가 아직 없음** — `message`를 그대로 보여 주면 된다), `401`, `502 AI_SERVER_ERROR`

### 준비 계획 기록 `GET /api/companies/plans?page=0&size=20`, `GET /api/companies/plans/{id}`

목록(공통 규칙). 목록 항목은 `id, company, readiness, createdAt`만 있고 `plan`은 없다. 상세는 만들기 응답과 같다.
본인 것만 볼 수 있고, 없거나 남의 것이면 `404 NOT_FOUND`.

## F-08 관심 공고

회원당 공고 하나에 한 건이라 **공고 id로 다룬다**(추천 응답의 `id`).
공고 id에 `#`이 들어 있으므로 경로에 넣을 때 반드시 `encodeURIComponent(jobId)`를 쓴다. 예: `jumpit#55644284` → `/api/interests/jumpit%2355644284`

상태(`status`): `INTERESTED`(관심) → `PREPARING`(준비 중) → `APPLIED`(지원 완료). 잘못 눌렀을 때를 위해 어느 상태로든 바꿀 수 있다.

### 저장 `PUT /api/interests/{jobId}`

본문 없음. 새로 저장하면 `201 Created`, 이미 저장돼 있으면 `200 OK`(두 번 눌러도 결과가 같다). 처음 상태는 `INTERESTED`.

```json
{
  "jobId": "jumpit#55644284", "title": "백엔드 개발자", "company": "당근", "location": "서울", "career": "신입",
  "deadline": "2026-12-20", "source": "점핏", "sourceUrl": "https://jumpit.example/55644284",
  "status": "INTERESTED", "savedAt": "2026-12-07T10:41:25Z", "statusChangedAt": "2026-12-07T10:41:25Z"
}
```

- 공고 정보는 저장할 때의 값이다(목록을 볼 때마다 다시 읽지 않는다).
- `deadline`은 **날짜**(`YYYY-MM-DD`, 한국 날짜 기준)이고 `null`이면 상시 채용이다. 추천 응답의 `deadline`(UTC 시각)과 형식이 다르다.

에러: `400`(공고 id 200자 초과), `401`, `404 NOT_FOUND`(없는 공고), `502 AI_SERVER_ERROR`

### 삭제 `DELETE /api/interests/{jobId}`

`204 No Content`. 저장하지 않은 공고여도 `204`.

### 상태 변경 `PATCH /api/interests/{jobId}`

```json
{ "status": "APPLIED" }
```

응답은 저장 응답과 같은 모양. 에러: `400`(없는 상태 값), `401`, `404`(저장하지 않은 공고)

### 목록 `GET /api/interests?status=PREPARING&page=0&size=20`

목록(공통 규칙). 최근 저장순. `status`를 빼면 전체. `items`의 각 항목은 저장 응답과 같은 모양이다.

에러: `400`(없는 상태 값, page·size 범위), `401`
