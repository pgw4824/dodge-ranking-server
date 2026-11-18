# dodge-ranking-server

Unity 게임 Dodge Survival에 온라인 랭킹을 붙이려고 만든 서버입니다.

- Java 21, Spring Boot 3.5, JPA, MySQL 8.0
- Unity 게임 리포: https://github.com/pgw4824/OnlineRankingSystem

## 시연 영상

Unity 게임 → Spring Boot 서버 → MySQL 저장 → 랭킹 표시

<!-- 아래 줄을 GitHub에 올린 영상 링크(https://github.com/user-attachments/assets/...)로 바꾸기 -->


https://github.com/user-attachments/assets/e9a7dcdc-ee08-4738-8005-8529e95ee29b



게임에 보이는 랭킹이 MySQL에 저장된 데이터와 같습니다.

| 게임 랭킹 화면 | MySQL 조회 결과 |
| :---: | :---: |
| <img src="images/game-ranking.png" alt="게임 랭킹 화면" width="400"> | <img src="images/db-result.png" alt="MySQL 조회 결과" width="400"> |

## API

```
POST /api/users      {"nickname":"player1"}
POST /api/scores     {"nickname":"player1","score":120}
GET  /api/rankings?limit=10
```

랭킹 응답은 `{"rankings":[{"nickname":"player1","score":120}, ...]}` 형태입니다.
Unity `JsonUtility`가 배열로 시작하는 JSON을 못 읽어서 한 번 감쌌습니다.

닉네임 규칙(2~12자, 한글/영문/숫자)은 클라이언트와 똑같이 서버에서도 검사합니다.

## 구현하면서

점수 등록 때 닉네임이 없으면 404를 주려고 했는데, Unity 쪽 코드를 보니 닉네임 등록 결과를 기다리지 않고 게임을 시작하고 있었습니다.
이러면 등록이 한 번 실패했을 때 404 때문에 그 판 점수가 그냥 사라집니다. 그래서 점수를 받을 때 닉네임이 없으면 같이 등록하도록 바꿨습니다.

같은 닉네임이 동시에 들어오면 둘 다 insert를 시도할 수 있어서, `UNIQUE` 제약에 걸리면 다시 조회하도록 했습니다.
curl로는 충돌이 안 나서 스레드 20개로 동시에 요청하는 테스트를 따로 만들어 확인했습니다.

랭킹 조회는 점수 목록을 가져온 뒤 닉네임을 하나씩 꺼내면 쿼리가 기록 수만큼 더 나가서(N+1), JOIN으로 한 번에 가져오게 했습니다.

점수 조작을 막으려고 게임 시작 시각을 기록해서 "플레이 시간에 비해 너무 높은 점수"를 거절하게 했는데, 게임 오버 직후 RESTART를 빨리 누르면 문제가 생길 수 있었습니다.
점수 요청과 새 판 시작 요청은 따로 가서 도착 순서가 보장되지 않는데, 새 판 시작이 먼저 오면 시작 시각이 덮어써져서 이전 판의 정상 점수가 거절됩니다.
그래서 시작 기록이 남아 있으면(= 이전 판 점수를 아직 못 받음) 덮어쓰지 않도록 했습니다. 1시간이 넘은 기록은 버려진 것으로 보고 새로 기록합니다.

## 실행

실행 순서: MySQL 실행 확인 → IntelliJ에서 서버 실행 → Unity Play (Use Server 체크, Server Url `http://localhost:8080`)

MySQL에 DB와 계정을 만듭니다.

```sql
CREATE DATABASE dodge_ranking CHARACTER SET utf8mb4;
CREATE USER 'dodge_app'@'localhost' IDENTIFIED BY '비밀번호';
GRANT SELECT, INSERT, UPDATE, DELETE, CREATE, ALTER, INDEX, REFERENCES
  ON dodge_ranking.* TO 'dodge_app'@'localhost';
```

DB 비밀번호는 환경변수 `DB_PASSWORD`로 넣고 `RankingServerApplication`을 실행하면 됩니다. (IntelliJ 실행 설정 → Environment variables)

`Access denied`가 뜨면 대부분 환경변수랑 계정 비밀번호가 다른 경우였습니다. `Unknown database`는 DB를 안 만든 경우.

테스트는 `./gradlew test`. H2로 돌아가서 MySQL 없어도 됩니다.

## 할 것

- AWS 배포
- HTTPS
- 점수 조작 추가 검증 (gameId 등)
  - 판마다 게임 번호(gameId)를 발급해서 점수와 시작 시각을 정확히 짝지어 검사 (AWS 배포 때 같이 진행)
  - 시작 요청 없이 점수만 보내면 시간 검사를 피할 수 있는 한계 (서버가 꺼졌던 판 점수를 살리려고 감수한 부분)
