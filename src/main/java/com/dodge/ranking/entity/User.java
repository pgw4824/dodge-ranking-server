// [역할] users 테이블과 연결되는 Entity 클래스. 닉네임 하나가 users 테이블의 한 줄(row)이 된다.
//
// - Entity: DB 테이블의 한 줄을 Java 객체로 표현한 것.
//   JPA(Hibernate)가 이 클래스를 보고 SQL(INSERT, SELECT 등)을 자동으로 만들어 준다.
// - 테이블 구조 (ddl-auto: update 가 이 클래스를 보고 자동 생성)
//   users ( id BIGINT PK AUTO_INCREMENT, nickname VARCHAR(12) NOT NULL UNIQUE, created_at DATETIME NOT NULL )
package com.dodge.ranking.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

// @Entity: 이 클래스는 DB 테이블과 연결된다고 JPA에 알려 준다.
// @Table(name = "users"): 연결할 테이블 이름. (user는 일부 DB에서 예약어라서 복수형 users로 정함)
@Entity
@Table(name = "users")
public class User {

    // @Id: 기본 키(Primary Key). 각 줄을 구분하는 번호.
    // @GeneratedValue(IDENTITY): 번호를 MySQL의 AUTO_INCREMENT가 1, 2, 3… 자동으로 매긴다.
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // @Column: 컬럼 세부 설정
    // - nullable = false → NOT NULL (값이 꼭 있어야 함)
    // - unique = true    → 같은 닉네임이 두 줄 들어가지 못하게 DB가 막는다.
    //                      (동시에 같은 닉네임 등록 요청이 와도 DB가 최종적으로 중복을 막아 준다)
    // - length = 12      → VARCHAR(12). 닉네임 최대 길이와 같게 맞춤
    @Column(nullable = false, unique = true, length = 12)
    private String nickname;

    // 처음 등록된 시각. updatable = false → 한 번 저장되면 UPDATE로 바뀌지 않는다.
    // Java의 createdAt(카멜 표기)은 DB에서 created_at(스네이크 표기)으로 자동 변환된다.
    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    // 마지막으로 게임을 시작한 시각. (점수 조작 검증 2단계)
    // - Unity는 게임을 시작할 때마다 POST /api/users를 보내므로, 그때 이 값을 기록한다.
    // - 점수가 들어오면 "지금 - 이 시각" 동안 낼 수 있는 점수인지 확인하고, 확인이 끝나면 비운다(null).
    //   → 게임 한 번 시작에 점수 한 번만 이 기록을 쓸 수 있다.
    // - null이면 시작 기록이 없는 것. (서버가 꺼져 있을 때 게임을 시작한 경우 등)
    // - nullable을 적지 않으면 기본값이 true → DB에서 NULL을 허용한다.
    //   (ddl-auto: update가 기존 users 테이블에 last_started_at 컬럼을 자동으로 추가한다)
    private LocalDateTime lastStartedAt;

    // JPA는 DB에서 읽은 값을 채울 때 "빈 객체"를 먼저 만들어야 해서 매개변수 없는 생성자가 꼭 필요하다.
    // protected: 다른 코드에서 new User()로 빈 객체를 함부로 만들지 못하게 막는다. (JPA는 사용 가능)
    protected User() {
    }

    // 새 닉네임을 등록할 때 사용하는 생성자. id는 DB가 정하므로 받지 않는다.
    public User(String nickname) {
        this.nickname = nickname;
        this.createdAt = LocalDateTime.now();
    }

    // getter: 필드 값을 읽는 메서드. setter는 만들지 않았다.
    // → 한 번 만든 닉네임이 코드 어딘가에서 몰래 바뀌는 일을 막는다.
    public Long getId() {
        return id;
    }

    public String getNickname() {
        return nickname;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getLastStartedAt() {
        return lastStartedAt;
    }

    // setter 대신 "무슨 일을 하는지" 이름이 드러나는 메서드로 값을 바꾼다.
    // 게임 시작 시각 기록
    public void markGameStarted(LocalDateTime startedAt) {
        this.lastStartedAt = startedAt;
    }

    // 점수 확인에 사용한 시작 기록을 지운다. (같은 시작 기록으로 점수를 또 보내지 못하게)
    public void clearGameStart() {
        this.lastStartedAt = null;
    }
}
