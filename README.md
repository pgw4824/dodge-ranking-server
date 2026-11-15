# Dodge Survival Ranking Server

Unity 2D 게임 **Dodge Survival**의 온라인 랭킹 서버입니다.
닉네임 등록, 점수 등록, 랭킹 조회 API를 제공합니다.

- Java 21 (Temurin), Spring Boot 3.5, Gradle
- Spring Data JPA (Hibernate), MySQL 8.0
- 테스트: JUnit 5, H2 메모리 DB

> 진행 중인 프로젝트입니다. API 상세와 설계 설명은 완성 후 정리할 예정입니다.

## API 요약

| 메서드 | 주소 | 요청 / 응답 |
|---|---|---|
| POST | `/api/users` | `{"nickname":"player1"}` → 이미 있는 닉네임이어도 200 |
| POST | `/api/scores` | `{"nickname":"player1","score":120}` |
| GET | `/api/rankings?limit=10` | `{"rankings":[{"nickname":"player1","score":120}, ...]}` |

- 닉네임: 2~12자, 한글·영문·숫자만 사용할 수 있습니다.

## 로컬 실행 방법

### 1. MySQL 준비 (MySQL Workbench, root 계정으로 접속)

**① DB가 있는지 확인**합니다. 없으면 서버 실행 시 `Unknown database 'dodge_ranking'` 오류가 납니다.

```sql
SHOW DATABASES;   -- 목록에 dodge_ranking이 있는지 확인

-- 없으면 생성 (utf8mb4: 한글·이모지까지 저장 가능한 문자셋)
CREATE DATABASE dodge_ranking CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
```

**② 앱 전용 계정을 만듭니다.** (처음 한 번만)

```sql
CREATE USER 'dodge_app'@'localhost' IDENTIFIED BY '비밀번호';
GRANT SELECT, INSERT, UPDATE, DELETE, CREATE, ALTER, INDEX, REFERENCES
  ON dodge_ranking.* TO 'dodge_app'@'localhost';
```

- 비밀번호에 `;`는 쓰지 않습니다. (IntelliJ 환경변수 구분 기호)
- DROP 권한과 다른 DB 권한은 주지 않습니다. (최소 권한 원칙)

### 2. 환경변수 설정 (IntelliJ)

DB 비밀번호는 코드에 쓰지 않고 환경변수로 받습니다.

`Run → Edit Configurations… → RankingServerApplication → Environment variables`

| 환경변수 | 필수 | 기본값 |
|---|---|---|
| `DB_PASSWORD` | O | 없음 |
| `DB_USERNAME` | | `dodge_app` |
| `DB_URL` | | `jdbc:mysql://localhost:3306/dodge_ranking?serverTimezone=Asia/Seoul&characterEncoding=UTF-8` |

### 3. 실행

`RankingServerApplication`의 `main`을 실행하고, 콘솔에서 아래 두 줄을 확인합니다.

```
HikariPool-1 - Start completed.        ← MySQL 연결 성공
Started RankingServerApplication ...   ← 서버 시작 완료 (http://localhost:8080)
```

### 서버가 시작되지 않을 때 확인 순서

| 순서 | 오류 메시지 | 원인 | 해결 |
|---|---|---|---|
| 1 | `Unknown database 'dodge_ranking'` | DB가 만들어지지 않음 | 위 ①의 `CREATE DATABASE` 실행 |
| 2 | `Access denied for user 'dodge_app'@'localhost'` | 환경변수 `DB_PASSWORD`가 없거나, MySQL 계정 비밀번호와 다름 | 실행 설정의 환경변수 확인 → 그래도 안 되면 아래 SQL로 계정 비밀번호를 환경변수와 똑같이 맞춤 |
| 3 | `Communications link failure` | MySQL 서버가 꺼져 있음 | Windows 서비스에서 MySQL80 시작 |

```sql
-- 계정 비밀번호를 다시 설정 (root로 실행)
ALTER USER 'dodge_app'@'localhost' IDENTIFIED BY '환경변수와_같은_비밀번호';
```

- 환경변수를 넣지 않으면 Spring이 `${DB_PASSWORD}`라는 글자 자체를 비밀번호로 보내서, 2번과 같은 `Access denied` 오류가 납니다.

## 테스트

```
./gradlew test
```

테스트는 H2 메모리 DB를 사용하므로 MySQL과 DB 비밀번호 없이도 실행됩니다.
