# BE API 명세

FE(moajob_FE)와 맞추는 명세. API를 추가·변경하면 같은 PR에서 이 문서를 고친다.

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
| 404 | `NOT_FOUND` | 대상 없음 |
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
