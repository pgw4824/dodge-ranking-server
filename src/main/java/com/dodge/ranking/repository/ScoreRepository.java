// [역할] scores 테이블에 접근하는 Repository. 점수 기록 저장·랭킹 조회를 담당한다.
//
// - JpaRepository<Score, Long>를 상속하면 save(저장) 등 기본 기능을 바로 쓸 수 있다. (UserRepository 설명 참고)
package com.dodge.ranking.repository;

import com.dodge.ranking.dto.RankingEntry;
import com.dodge.ranking.entity.Score;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface ScoreRepository extends JpaRepository<Score, Long> {

    // 랭킹 조회: 점수 높은 순, 점수가 같으면 먼저 기록한 순으로 상위 N개
    //
    // @Query: 메서드 이름 규칙 대신 쿼리를 직접 적는다. 여기 쓰는 것은 SQL이 아니라 JPQL이다.
    // - JPQL: 테이블·컬럼 대신 Entity 클래스·필드 이름(Score, s.score, s.createdAt)으로 쓰는 쿼리.
    //   Hibernate가 실제 SQL(scores 테이블, created_at 컬럼)로 바꿔 실행한다.
    // - JOIN s.user u : Score의 user 필드(@ManyToOne)를 따라 users 테이블과 연결한다.
    // - SELECT new …RankingEntry(u.nickname, s.score) : 조회 결과를 바로 RankingEntry 객체로 만든다.
    //   (Entity 전체가 아니라 필요한 두 값만 가져온다)
    // - ORDER BY 마지막의 s.id ASC : 점수와 기록 시각까지 같으면 먼저 저장된(id가 작은) 기록을 위에.
    //   정렬 기준이 완전히 정해지지 않으면 조회할 때마다 순서가 바뀔 수 있어서 넣었다.
    //
    // ※ JOIN으로 한 번에 가져오는 이유 (N+1 문제 방지)
    //   Score 목록만 먼저 가져온 뒤 score.getUser().getNickname()을 부르면,
    //   user가 LAZY라서 기록 10개마다 users 조회가 1번씩 더 실행된다. (1 + 10번 = N+1번)
    //   JOIN을 쓰면 쿼리 1번으로 끝난다.
    //
    // Pageable: 몇 개를 가져올지 정하는 객체. PageRequest.of(0, 10) → 첫 페이지 10개 → SQL의 LIMIT 10
    @Query("""
            SELECT new com.dodge.ranking.dto.RankingEntry(u.nickname, s.score)
            FROM Score s JOIN s.user u
            ORDER BY s.score DESC, s.createdAt ASC, s.id ASC
            """)
    List<RankingEntry> findTopRankings(Pageable pageable);
}
