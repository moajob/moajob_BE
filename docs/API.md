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
      "wishCompany": true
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

- FE `JobDto`의 `saved`(관심 공고 여부)는 F-08을 만들 때 추가한다. 지금은 내려가지 않는다.
- 적합도는 내 프로필(`/api/users/me/profile`) 기준이다. 프로필이 비어 있으면 낮게 나온다.

에러: `400 INVALID_REQUEST`(limit 범위·형식), `401 UNAUTHORIZED`, `502 AI_SERVER_ERROR`
