// [역할] scores 테이블과 연결되는 Entity 클래스. 게임 한 판의 기록이 한 줄이 된다.
//
// - 판마다 한 줄씩 쌓이므로 같은 사람이 여러 줄을 가질 수 있다. (랭킹에 같은 닉네임이 여러 번 나올 수 있음)
// - 테이블 구조
//   scores ( id BIGINT PK AUTO_INCREMENT,
//            user_id BIGINT NOT NULL → users.id 를 가리키는 외래 키(FK),
//            score INT NOT NULL,
//            created_at DATETIME NOT NULL )
//   인덱스: (score DESC, created_at ASC) → 랭킹 조회 정렬 순서와 똑같이 만들어 둠
package com.dodge.ranking.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

// @Table(indexes = ...): 테이블에 인덱스를 만든다.
// - 인덱스: 책의 "찾아보기"처럼 미리 정렬해 둔 목록. 랭킹 조회(점수 높은 순, 같으면 먼저 기록한 순)를
//   할 때 전체 기록을 매번 정렬하지 않고 이 목록의 앞에서부터 limit개만 읽으면 된다.
// - columnList = "score DESC, created_at ASC": 랭킹 조회의 ORDER BY 순서와 똑같이 맞췄다.
@Entity
@Table(name = "scores", indexes = {
        @Index(name = "idx_scores_ranking", columnList = "score DESC, created_at ASC")
})
public class Score {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // @ManyToOne: "여러 개(Score) → 하나(User)" 관계. 한 사람(User)이 여러 판의 기록(Score)을 가진다.
    // - fetch = LAZY: Score를 읽을 때 User는 바로 읽지 않고, 실제로 user를 사용할 때 읽는다. (불필요한 조회 방지)
    // - optional = false: 기록에는 반드시 주인(User)이 있어야 한다.
    // @JoinColumn(name = "user_id"): scores 테이블에 user_id 컬럼(외래 키)을 만들어 users.id와 연결한다.
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    // 점수. int(기본형)는 null이 될 수 없어서 DB에서도 NOT NULL로 맞춘다.
    @Column(nullable = false)
    private int score;

    // 기록한 시각. 점수가 같을 때 먼저 기록한 사람을 위에 보여주는 데 사용한다.
    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    // JPA용 기본 생성자 (User 클래스 설명 참고)
    protected Score() {
    }

    // 새 기록을 저장할 때 사용하는 생성자
    public Score(User user, int score) {
        this.user = user;
        this.score = score;
        this.createdAt = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public User getUser() {
        return user;
    }

    public int getScore() {
        return score;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
