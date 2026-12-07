# moajob_BE

모아잡 백엔드 (Spring Boot 3.5, Java 21).

- 작업 규칙(사람·AI 도구 공통): [CLAUDE.md](CLAUDE.md)
- 구조와 기능별 연동: [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md)
- 작업 목록: [docs/ROADMAP.md](docs/ROADMAP.md)
- AI 서버 명세: [moajob_AI/docs/API.md](https://github.com/moajob/moajob_AI/blob/main/docs/API.md)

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
