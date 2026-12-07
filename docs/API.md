# BE API 명세

FE(moajob_FE)와 맞추는 명세. API를 추가·변경하면 같은 커밋에서 이 문서를 고친다.

## 공통

- 경로 접두사: `/api`
- 본문: `application/json` (UTF-8)
- 시각은 ISO-8601 UTC 문자열이다. 예: `"2026-12-14T00:00:00Z"`
- 인증: 로그인으로 받은 토큰을 헤더에 넣는다. `Authorization: Bearer <accessToken>`
  - "인증 불필요"라고 적힌 경로 말고는 모두 토큰이 있어야 한다. 없거나 틀리거나 만료되면 `401 UNAUTHORIZED`.
  - 토큰은 7일 동안 유효하고, 리프레시 토큰은 없다. 401을 받으면 로그인 화면으로 보낸다.
- 에러 응답은 항상 아래 모양이다. FE는 `code`로 분기한다.

```json
{ "code": "DUPLICATE_NICKNAME", "message": "이미 사용 중인 닉네임입니다." }
```

| 상태 | code | 언제 |
|---|---|---|
| 400 | `INVALID_REQUEST` | 입력 형식 오류. `message`에 첫 번째로 걸린 필드와 이유 |
| 401 | `UNAUTHORIZED` | 토큰 없음, 틀림, 만료 |
| 401 | `INVALID_CREDENTIALS` | 로그인 실패 (닉네임 또는 비밀번호가 틀림. 어느 쪽인지는 알려 주지 않음) |
| 403 | `FORBIDDEN` | 권한 없음 |
| 404 | `NOT_FOUND` | 대상 없음, 없는 경로 |
| 405 | `INVALID_REQUEST` | 경로는 있지만 지원하지 않는 메서드 |
| 409 | `DUPLICATE_NICKNAME` | 이미 쓰는 닉네임으로 가입 |
| 500 | `INTERNAL_ERROR` | 서버 오류 |
| 502 | `AI_SERVER_ERROR` | AI 서버 호출 실패 |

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

인증 필요.

응답 `200 OK`

```json
{ "id": 1, "nickname": "환희" }
```

에러: `401 UNAUTHORIZED`, `404 NOT_FOUND`(토큰은 유효하지만 회원이 없어진 경우)

### 내 프로필 `GET /api/users/me/profile`, `PUT /api/users/me/profile`

인증 필요. 맞춤 공고 추천(F-03)과 이력서 수정(F-04)에 쓰인다. 요청과 응답이 같은 모양이다.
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

## F-03 공고

### 맞춤 공고 추천 `GET /api/jobs/recommendations`

인증 필요. 로그인 회원의 프로필로 AI 서버가 고른 공고를 적합도 높은 순으로 준다. 희망 기업 공고가 위로 온다.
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
| `baseDate` | 추천을 계산한 시각(UTC). 공고는 하루 한 번 03:00(KST)에 수집된다 |
| `id` | 문자열. `#`이 들어 있으니 주소에 넣을 때 인코딩한다(`%23`) |
| `fitScore` | 0~100 적합도 |
| `deadline` | 마감 시각(UTC). `null`이면 상시 채용 |
| `source` | 출처 표시 이름(예: `점핏`, `쿠팡 채용페이지`) |
| `sourceUrl` | 원문 주소. 링크로 열 수 없는 값이면 `null` |
| `wishCompany` | 희망 기업 공고면 `true` |
| `saved` | 내가 관심 공고로 저장했으면 `true` |

- 적합도는 내 프로필(`/api/users/me/profile`) 기준이다. 프로필이 비어 있으면 낮게 나온다.

에러: `400 INVALID_REQUEST`(limit 범위·형식), `401 UNAUTHORIZED`, `502 AI_SERVER_ERROR`

## F-04 이력서 수정

이력서는 개인정보다. 원본 이력서는 저장하지 않고 수정 결과만 저장한다. 본인 기록만 볼 수 있다.

### 내 이력서 올리기 `PUT /api/resumes/me`

인증 필요. 이력서 파일을 올리면 서버가 글을 뽑아 "내 이력서"로 저장한다. 회원당 하나이고, 다시 올리면 바꿔 끼운다. 원본 파일은 저장하지 않는다.

요청: `multipart/form-data`, 필드 이름 `file`. PDF, Word(.docx), 한글(.hwp), .txt, .md / 10MB 이하.

```js
const form = new FormData();
form.append("file", file);
fetch("/api/resumes/me", { method: "PUT", body: form, headers: { Authorization: `Bearer ${token}` } });
```

응답 `200 OK` (`GET /api/resumes/me`도 같은 모양)

```json
{ "filename": "이력서.pdf", "text": "뽑은 글", "chars": 17, "truncated": false, "uploadedAt": "2026-12-07T10:35:38Z" }
```

- `truncated`가 `true`면 30,000자에서 잘렸다는 뜻이다. 안내를 띄운다.
- 사용자에게 `text`를 보여 주고 고칠 수 있게 하려면, 고친 글을 이력서 수정 요청의 `resumeText`로 보내면 된다.

에러: `400 INVALID_REQUEST`(파일 없음, 빈 파일, 10MB 초과, 지원하지 않는 형식, 스캔한 이미지 PDF, 암호 걸린 파일. **`message`를 그대로 사용자에게 보여 주면 된다**), `401`, `502 AI_SERVER_ERROR`

### 내 이력서 조회·삭제 `GET /api/resumes/me`, `DELETE /api/resumes/me`

인증 필요. 올린 적이 없으면 `GET`은 `404 NOT_FOUND`. `DELETE`는 `204 No Content`이고, 없어도 `204`다.

### 이력서 수정 요청 `POST /api/resumes/tailorings`

인증 필요. AI(Claude)를 불러 **수십 초(최대 120초)** 걸린다. FE는 로딩 화면을 띄우고, 요청 타임아웃을 120초 이상으로 둔다.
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

에러: `400 INVALID_REQUEST`, `401 UNAUTHORIZED`, `404 NOT_FOUND`(없는 공고), `502 AI_SERVER_ERROR`

### 내 이력서 수정 기록 `GET /api/resumes/tailorings?page=0&size=20`

인증 필요. 최신순. `page`는 0부터, `size`는 1~100. **목록에는 이력서 본문(`tailoredResume`, `changes` 등)이 없다.**

```json
{
  "items": [{ "id": 1, "jobId": "jumpit#55644284", "jobTitle": "백엔드 개발자", "company": "당근", "createdAt": "2026-12-07T10:30:35Z" }],
  "page": 0, "size": 20, "totalElements": 1
}
```

### 이력서 수정 기록 상세 `GET /api/resumes/tailorings/{id}`

인증 필요. 응답은 수정 요청의 응답과 같다. 없거나 **다른 사람의 기록이면 `404 NOT_FOUND`**(있는지도 알려 주지 않는다).

## F-08 관심 공고

인증 필요. 회원당 공고 하나에 한 건이라 **공고 id로 다룬다**(추천 응답의 `id`).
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

에러: `401`, `404 NOT_FOUND`(없는 공고), `502 AI_SERVER_ERROR`

### 삭제 `DELETE /api/interests/{jobId}`

`204 No Content`. 저장하지 않은 공고여도 `204`.

### 상태 변경 `PATCH /api/interests/{jobId}`

```json
{ "status": "APPLIED" }
```

응답은 저장 응답과 같은 모양. 에러: `400`(없는 상태 값), `401`, `404`(저장하지 않은 공고)

### 목록 `GET /api/interests?status=PREPARING&page=0&size=20`

최근 저장순. `status`를 빼면 전체. `size`는 1~100.

```json
{ "items": [ /* 저장 응답과 같은 모양 */ ], "page": 0, "size": 20, "totalElements": 1 }
```
