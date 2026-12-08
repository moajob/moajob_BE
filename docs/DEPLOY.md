# EC2 한 대 배포

nginx(FE 화면 + `/api` 중계) · BE · AI 서버 · PostgreSQL을 EC2 한 대에서 docker compose로 띄운다.
설정 파일: `deploy/docker-compose.yml`, `deploy/nginx.conf`, `deploy/env.example`.

```
브라우저 ──:80──▶ nginx ──/api/──▶ be:8080 ──▶ postgres:5432 (볼륨 pgdata)
                    │                 └──────▶ ai:8000 ──▶ Claude API
                    └── / ─▶ FE dist(정적 파일)        └──▶ DynamoDB moajob-jobs (IAM 역할)
```

- 밖으로 여는 포트는 **80(웹)과 22(SSH)** 뿐이다. 8080·8000·5432는 compose 내부 네트워크에만 있어 호스트 포트가 없다.
- FE와 BE가 같은 주소로 나가므로 CORS 설정이 필요 없다. FE는 API를 `/api/...`(상대 경로)로 부른다.
- 키·비밀번호는 EC2의 `deploy/.env`에만 둔다. 이 저장소·채팅에 남기지 않는다.

## 1. EC2 설정 (AWS 콘솔, 처음 한 번)

### 1-1. 인스턴스 크기
JVM + PostgreSQL + AI 서버(worker 2개)가 같이 돈다. **메모리 2GB 이상(t3.small 이상)** 이 필요하다. 1GB(t2/t3.micro)는 빌드나 실행 중 메모리가 모자라 멈춘다.
EC2 콘솔 → 인스턴스 → 인스턴스 유형에서 확인한다. 바꾸려면 인스턴스 중지 → 작업 → 인스턴스 설정 → 인스턴스 유형 변경 → 시작.
(중지했다 켜면 공인 IP가 바뀐다. 고정하려면 탄력적 IP(Elastic IP)를 붙인다.)

**디스크는 20GB 이상(권장 30GB).** 기본 8GB는 JDK·Python·PostgreSQL·nginx 이미지와 빌드 중 받는 라이브러리, 스왑 파일로 차서
`docker compose up --build`가 `No space left on device`로 실패한다(2026-12-08 실제로 겪음). 이미 만든 인스턴스는 끄지 않고 늘린다.

1. EC2 콘솔 → 인스턴스 → **스토리지** 탭 → 볼륨 ID → **작업 → 볼륨 수정** → 크기 `30` → 수정
2. EC2 안에서(`lsblk`로 디스크 이름 확인, 대부분 `nvme0n1`. `xvda`면 이름만 바꾼다):
   ```bash
   sudo growpart /dev/nvme0n1 1
   sudo resize2fs /dev/nvme0n1p1      # Amazon Linux(xfs)면: sudo xfs_growfs -d /
   df -h /
   ```
3. 실패한 빌드가 남긴 캐시 지우기: `docker builder prune -af`

### 1-2. 보안 그룹 (인바운드)
| 포트 | 소스 | 용도 |
|---|---|---|
| 22 | 내 IP | SSH |
| 80 | 0.0.0.0/0 | 웹 |

8080·8000·5432는 **추가하지 않는다.** 이미 열려 있으면 지운다.

### 1-3. IAM 역할: DynamoDB `moajob-jobs` 읽기 (ROADMAP "EC2 IAM 역할")
AI 서버가 공고 테이블을 읽을 권한이다. 액세스 키를 서버에 넣는 대신 EC2에 역할을 붙인다.

1. IAM 콘솔 → **역할** → **역할 생성** → 신뢰할 수 있는 엔터티: **AWS 서비스**, 사용 사례: **EC2** → 다음
2. 권한 정책 화면에서 아무것도 고르지 않고 다음 → 이름 `moajob-ec2-role` → 생성
3. 만든 역할 → **권한 추가** → **인라인 정책 생성** → JSON 탭에 아래를 붙여 넣는다. `<계정ID>`는 콘솔 오른쪽 위 계정 메뉴의 12자리 숫자다.
   ```json
   {
     "Version": "2012-10-17",
     "Statement": [{
       "Effect": "Allow",
       "Action": ["dynamodb:GetItem", "dynamodb:Scan", "dynamodb:Query"],
       "Resource": "arn:aws:dynamodb:ap-southeast-2:<계정ID>:table/moajob-jobs"
     }]
   }
   ```
   정책 이름 `moajob-jobs-read` → 생성
4. EC2 콘솔 → 인스턴스 선택 → **작업 → 보안 → IAM 역할 수정** → `moajob-ec2-role` → 저장
5. **메타데이터 hop limit을 2로.** 같은 화면에서 **작업 → 인스턴스 설정 → 인스턴스 메타데이터 옵션 수정** → *메타데이터 응답 홉 제한*을 `2`로 저장.
   기본값 1이면 도커 컨테이너 안(AI 서버)에서 역할 자격 증명을 못 받아 DynamoDB 호출이 실패한다.

## 2. EC2에 도커 설치 (SSH 접속 후 처음 한 번)

```bash
ssh -i <키파일>.pem ec2-user@<EC2 공인 IP>      # Ubuntu AMI면 ubuntu@
cat /etc/os-release | head -2                    # OS 확인
```

**Amazon Linux 2023**
```bash
sudo dnf install -y docker git
sudo systemctl enable --now docker
sudo usermod -aG docker ec2-user
# compose·buildx 플러그인(AL2023 패키지에 없음)
sudo mkdir -p /usr/local/lib/docker/cli-plugins
sudo curl -sSL "https://github.com/docker/compose/releases/download/v2.39.2/docker-compose-linux-$(uname -m)" -o /usr/local/lib/docker/cli-plugins/docker-compose
ARCH=$(uname -m | sed 's/x86_64/amd64/;s/aarch64/arm64/')
sudo curl -sSL "https://github.com/docker/buildx/releases/download/v0.26.1/buildx-v0.26.1.linux-${ARCH}" -o /usr/local/lib/docker/cli-plugins/docker-buildx
sudo chmod +x /usr/local/lib/docker/cli-plugins/*
exit   # 그룹 적용을 위해 다시 접속
```

**Ubuntu**
```bash
curl -fsSL https://get.docker.com | sudo sh
sudo usermod -aG docker ubuntu
exit   # 다시 접속
```

다시 접속한 뒤 `docker compose version`이 나오면 된다.

**스왑 2GB** (메모리가 빠듯할 때 빌드가 죽지 않게. 한 번만)
```bash
sudo fallocate -l 2G /swapfile && sudo chmod 600 /swapfile && sudo mkswap /swapfile && sudo swapon /swapfile
echo '/swapfile none swap sw 0 0' | sudo tee -a /etc/fstab
```

## 3. 코드 받기

세 저장소를 한 폴더에 나란히 둔다. compose가 이 위치를 기준으로 찾는다.

```bash
mkdir -p ~/moajob && cd ~/moajob
git clone https://github.com/moajob/moajob_BE.git
git clone https://github.com/moajob/moajob_AI.git
git clone https://github.com/moajob/moajob_FE.git     # FE 빌드가 준비되면
```

비공개 저장소라 비밀번호를 물으면 GitHub 개인 액세스 토큰(읽기 권한)을 쓴다.

### FE 빌드
FE는 `moajob_FE/dist`를 nginx가 그대로 보여 준다. EC2에 Node를 설치하지 않고 도커로 빌드한다.
```bash
cd ~/moajob/moajob_FE
docker run --rm -v "$PWD":/app -w /app node:22 sh -c "npm ci && npm run build"
```
FE가 아직 없으면 이 단계를 건너뛴다(화면은 404, `/api`는 동작).
nginx가 이미 떠 있는 상태에서 빌드했다면 `docker compose restart nginx`를 해야 새 화면이 보인다.

## 4. 환경변수

```bash
cd ~/moajob/moajob_BE/deploy
cp env.example .env
openssl rand -base64 24    # → DB_PASSWORD
openssl rand -base64 48    # → JWT_SECRET
nano .env                  # 값 채우기
chmod 600 .env
```

- `FRONTEND_BASE_URL=http://<EC2 공인 IP>`
- 메일(SES) 값은 비워 둬도 된다. 메일만 안 나가고 나머지는 동작한다. 채우는 법: `docs/SES.md`
- **`DB_PASSWORD`는 처음 띄운 뒤 바꾸지 않는다.** PostgreSQL은 처음 볼륨을 만들 때만 비밀번호를 정한다. 나중에 `.env`만 바꾸면 BE가 접속에 실패한다.

## 5. 띄우기

```bash
cd ~/moajob/moajob_BE/deploy
docker compose up -d --build       # 처음 빌드는 5~10분
docker compose ps                  # be가 (healthy)면 성공
```

확인:
```bash
curl -s http://localhost/api/users -X POST -H 'Content-Type: application/json' \
  -d '{"nickname":"deploytest","password":"password1234"}'          # {"id":1,...}
docker compose exec ai python -c "import boto3; print(boto3.client('sts').get_caller_identity()['Arn'])"
#  → ...assumed-role/moajob-ec2-role/... 이면 IAM 역할 OK
```
내 PC 브라우저에서 `http://<EC2 공인 IP>`로 접속한다.

## 6. 운영

| 하고 싶은 것 | 명령 (`~/moajob/moajob_BE/deploy`에서) |
|---|---|
| 로그 보기 | `docker compose logs -f be` (ai, nginx, postgres도 같음) |
| BE 코드 갱신 | `git -C .. pull && docker compose up -d --build be` |
| AI 코드 갱신 | `git -C ../../moajob_AI pull && docker compose up -d --build ai` |
| FE 갱신 | FE `git pull` → 3단계 빌드 → `docker compose restart nginx` (빌드가 `dist`를 지우고 새로 만들어서, 재시작하지 않으면 nginx가 지워진 옛 폴더를 계속 본다) |
| `.env` 바꾼 뒤 적용 | `docker compose up -d` |
| 전체 중지 | `docker compose down` (**`-v`를 붙이면 DB가 지워진다**) |
| DB 백업 | `docker compose exec -T postgres pg_dump -U moajob moajob > ~/backup-$(date +%F).sql` |
| DB 접속 | `docker compose exec postgres psql -U moajob moajob` |

- 스키마 변경은 `src/main/resources/db/migration/V2__설명.sql`처럼 새 파일로 추가한다. BE가 뜰 때 Flyway가 적용한다. 이미 적용된 V1 파일은 고치지 않는다(고치면 BE가 체크섬 오류로 뜨지 않는다).
- EC2 재부팅 후에도 `restart: unless-stopped`라 자동으로 다시 뜬다.

## 7. 나중에

- **HTTPS**: 지금은 HTTP라 로그인 토큰이 암호화 없이 오간다. 도메인을 연결하면 Let's Encrypt 인증서를 nginx에 붙이고 443을 연다. SES도 도메인이 있어야 보내는 주소 인증이 깔끔하다.
- **DB 백업 자동화**: 위 `pg_dump`를 cron으로 매일 돌리고 S3에 올린다.
