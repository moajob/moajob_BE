# 마감 알림 메일: AWS SES 설정

BE는 메일을 SMTP로 보낸다(`SmtpEmailAdapter`). SES의 SMTP 접속을 쓰면 **코드 변경 없이 환경변수만** 넣으면 된다.
이 문서의 AWS 작업은 콘솔에서 직접 한다. 키·비밀번호는 이 저장소·채팅·`application.yml`에 남기지 않는다.

## 0. 먼저 알아 둘 것

- **샌드박스**: 새 SES 계정은 샌드박스 상태다. **인증한 주소로만** 보낼 수 있고, 하루 200통·초당 1통으로 제한된다.
  실제 회원에게 보내려면 3단계의 "프로덕션 액세스 요청"이 필요하다(보통 하루 안팎 걸린다).
- **리전**: 서울(`ap-northeast-2`)을 쓴다. AI 쪽 DynamoDB 리전과 같을 필요는 없다. SMTP 계정은 리전마다 따로다.
- **비용**: EC2에서 보내면 매달 일정량까지 무료이고, 넘으면 1,000통당 약 0.1달러 수준이다(정확한 값은 AWS 요금 페이지 확인).

## 1. 보내는 주소 인증 (Identity)

SES 콘솔(서울 리전) → **Identities** → **Create identity**

| 선택지 | 언제 | 할 일 |
|---|---|---|
| **도메인** (권장) | 도메인이 있을 때 | 도메인 입력 → Easy DKIM 켜기 → 나온 CNAME 3개를 DNS에 추가 → 상태가 Verified가 될 때까지 대기 |
| 메일 주소 하나 | 도메인이 없을 때 | 주소 입력 → 그 주소로 온 확인 링크 클릭 |

- 보내는 주소 예: `noreply@도메인`
- Gmail 같은 무료 메일 주소를 보내는 주소로 쓰면 받는 쪽에서 스팸으로 분류될 수 있다. 도메인이 있으면 도메인 인증을 쓴다.

## 2. 샌드박스에서 먼저 시험

샌드박스에서는 받는 주소도 인증해야 한다. 1단계와 같은 방법으로 본인 메일 주소를 "메일 주소" identity로 추가해 둔다.

## 3. 프로덕션 액세스 요청

SES 콘솔 → **Account dashboard** → **Request production access**

- Mail type: **Transactional**
- Website URL: 서비스 주소
- 사용 사례 설명 예: "취업 준비 서비스에서, 사용자가 직접 켠 경우에만 관심 공고의 마감 임박 알림을 하루 최대 한 통 보냅니다. 사용자는 설정에서 언제든 끌 수 있고, 메일 안에 설정 링크가 있습니다. 반송·수신 거부는 SES 계정 수준 차단 목록(suppression list)으로 관리합니다."
- 승인 전까지는 2단계처럼 인증한 주소로만 시험한다.

## 4. SMTP 계정 만들기

SES 콘솔 → **SMTP settings** → **Create SMTP credentials**

- SES 전송 권한만 가진 IAM 사용자가 만들어지고, **SMTP 사용자 이름·비밀번호가 한 번만** 보인다. 바로 안전한 곳(비밀번호 관리자)에 저장한다.
- IAM 콘솔의 일반 액세스 키와는 다르다. 일반 액세스 키를 SMTP 비밀번호로 쓰면 로그인이 실패한다.
- 같은 화면의 SMTP endpoint를 확인한다: `email-smtp.ap-northeast-2.amazonaws.com`

## 5. BE 환경변수

EC2의 `~/moajob/moajob_BE/deploy/.env`에 넣고 `docker compose up -d`로 적용한다(`docs/DEPLOY.md` 4단계). 저장소에 올리지 않는다.

```bash
SPRING_MAIL_HOST=email-smtp.ap-northeast-2.amazonaws.com
SPRING_MAIL_PORT=587
SPRING_MAIL_USERNAME=<4단계 SMTP 사용자 이름>
SPRING_MAIL_PASSWORD=<4단계 SMTP 비밀번호>
MAIL_FROM=noreply@<1단계에서 인증한 도메인>
FRONTEND_BASE_URL=https://<서비스 주소>
```

- 587 포트 + STARTTLS를 쓴다(기본 설정). BE는 STARTTLS가 안 되면 보내지 않고 실패한다.
- EC2는 25번 포트 발송을 막아 두지만 587은 막지 않는다. 보안 그룹의 아웃바운드가 기본값(모두 허용)이면 따로 열 것은 없다.
- `MAIL_FROM`이 비어 있거나 `SPRING_MAIL_HOST`가 없으면 BE는 메일을 보내지 않고 로그에 경고만 남긴다.

## 6. 동작 확인

1. 앱에서 알림 설정에 **인증해 둔 본인 주소**를 넣고 켠다(`PUT /api/notifications/settings`). 관심 공고 하나를 저장하고, 그 공고의 마감까지 남은 날을 `daysBefore`에 넣는다.
2. 오전 9시까지 기다리지 않으려면 발송 주기를 잠깐 바꿔 띄운다: `deploy/docker-compose.yml`의 be `environment`에 `MOAJOB_NOTIFICATION_CRON: "0 */1 * * * *"`(1분마다)를 넣고 `docker compose up -d be`. 확인 뒤 반드시 지우고 다시 적용한다.
3. BE 로그(`docker compose logs -f be`)에서 `마감 알림 메일 1통 보냄`을 확인하고 메일함(스팸함 포함)을 본다. 같은 알림은 다시 보내지 않으므로 두 번째 실행부터는 `0통`이 정상이다.
4. 실패하면 로그의 예외 이름을 본다.
   - `MailAuthenticationException`: SMTP 사용자 이름·비밀번호 또는 리전이 틀림
   - `MailSendException`과 "Email address is not verified": 샌드박스에서 인증하지 않은 주소로 보냄

## 7. 운영하면서

- SES 콘솔 → **Reputation metrics**에서 반송률(bounce)·스팸 신고율(complaint)을 가끔 본다. 높아지면 AWS가 발송을 멈출 수 있다.
- **Account-level suppression list**를 켜 둔다(반송·신고된 주소로 다시 보내지 않음).
- 지금은 회원이 적어 메일을 한 통씩 차례로 보낸다. SES 초당 한도(프로덕션 기본 14통/초 안팎)에 닿을 만큼 회원이 늘면 발송 속도 조절을 추가한다.
- 나중에 고려: 알림 메일 주소 소유 확인(인증 메일) → 남의 주소로 보내는 일과 반송을 줄인다. SMTP 비밀번호 대신 EC2 IAM 역할로 SES API를 부르는 방식으로 바꾸면 비밀번호 관리가 없어진다.
