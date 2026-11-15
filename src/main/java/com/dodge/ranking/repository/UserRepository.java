// [역할] users 테이블에 접근하는 Repository. 닉네임 저장·조회를 담당한다.
//
// - interface만 만들고 내용(구현)은 쓰지 않는다. Spring Data JPA가 실행 중에 구현 객체를 자동으로 만들어 준다.
// - JpaRepository<User, Long>: "User Entity를 다루고, 기본 키(id) 타입은 Long"이라는 뜻.
//   이것만 상속해도 save(저장), findById(id로 조회), findAll(전체 조회), count, delete 등을 바로 쓸 수 있다.
package com.dodge.ranking.repository;

import com.dodge.ranking.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

    // 메서드 이름 규칙으로 쿼리 자동 생성: findBy + 필드이름(Nickname)
    // → SELECT * FROM users WHERE nickname = ? 를 Spring Data JPA가 만들어 실행한다.
    //
    // Optional<User>: 결과가 "있을 수도, 없을 수도" 있다는 것을 표현하는 상자.
    // null을 직접 돌려주지 않으므로, 사용하는 쪽에서 "없는 경우" 처리를 빠뜨리기 어렵다.
    Optional<User> findByNickname(String nickname);
}
