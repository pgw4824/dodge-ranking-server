// [역할] scores 테이블에 접근하는 Repository. 점수 기록 저장·조회를 담당한다.
//
// - JpaRepository<Score, Long>를 상속하면 save(저장) 등 기본 기능을 바로 쓸 수 있다. (UserRepository 설명 참고)
// - 랭킹 조회(점수 높은 순 상위 N개) 메서드는 6단계에서 추가한다.
package com.dodge.ranking.repository;

import com.dodge.ranking.entity.Score;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ScoreRepository extends JpaRepository<Score, Long> {
}
