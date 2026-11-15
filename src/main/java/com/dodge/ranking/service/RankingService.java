// [역할] 랭킹 서버의 핵심 규칙을 처리하는 Service. (닉네임 등록, 점수 등록, 랭킹 조회)
//
// - Controller는 "HTTP 요청을 받고 응답하는 일"만, Service는 "실제 규칙 처리"만, Repository는 "DB 접근"만 맡는다.
//   이렇게 역할을 나누면(계층 구조) 각 부분을 따로 이해하고 테스트하기 쉽다.
package com.dodge.ranking.service;

import com.dodge.ranking.dto.RankingEntry;
import com.dodge.ranking.entity.Score;
import com.dodge.ranking.entity.User;
import com.dodge.ranking.repository.ScoreRepository;
import com.dodge.ranking.repository.UserRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.util.List;

// @Service: 이 클래스를 Service 역할의 Bean(Spring이 만들고 관리하는 객체)으로 등록한다.
//           Controller에서 new 없이 받아서 쓸 수 있게 된다.
@Service
public class RankingService {

    // 랭킹 조회 개수 범위. 너무 큰 값(예: limit=1000000)으로 DB에 부담을 주는 것을 막는다.
    private static final int MIN_LIMIT = 1;
    private static final int MAX_LIMIT = 100;

    private final UserRepository userRepository;
    private final ScoreRepository scoreRepository;

    // 생성자 주입(Dependency Injection): 필요한 객체(Repository)를 직접 new 하지 않고 생성자로 받는다.
    // Spring이 Bean으로 관리 중인 Repository 구현 객체를 자동으로 넣어 준다. (생성자가 하나면 @Autowired 생략 가능)
    // final로 선언해서 한 번 받은 뒤 바뀌지 않게 한다.
    public RankingService(UserRepository userRepository, ScoreRepository scoreRepository) {
        this.userRepository = userRepository;
        this.scoreRepository = scoreRepository;
    }

    // 점수 등록. 판마다 새 줄로 저장한다. (같은 사람이 랭킹에 여러 번 나올 수 있음)
    //
    // 닉네임이 아직 없으면 자동으로 등록한 뒤 저장한다. (404로 거절하지 않음)
    // 이유: Unity는 게임 시작 때 닉네임 등록(POST /api/users) 결과를 기다리지 않고 게임을 진행한다.
    //       서버가 잠깐 끊겨 등록이 실패했어도 게임 오버 때 점수 등록은 그대로 들어오므로,
    //       거절하면 그 판의 점수가 사라진다.
    //
    // ※ 이 메서드도 @Transactional을 붙이지 않았다. registerUser 안의 "충돌 시 재조회"가 동작하려면
    //   닉네임 저장이 따로 실행되어야 하기 때문이다. (registerUser 설명 참고)
    //   그래서 닉네임 등록은 성공하고 점수 저장만 실패하는 경우가 생길 수 있는데,
    //   닉네임만 남는 것은 문제가 없다. (어차피 다시 시작할 때 등록되는 값)
    public void submitScore(String nickname, int score) {
        User user = registerUser(nickname);
        scoreRepository.save(new Score(user, score));
    }

    // 랭킹 조회. 점수 높은 순으로 최대 limit개를 돌려준다. 기록이 없으면 빈 목록.
    // limit이 범위를 벗어나면 오류 대신 가까운 값으로 맞춘다. (0 이하 → 1, 100 초과 → 100)
    public List<RankingEntry> getTopRankings(int limit) {
        int safeLimit = Math.max(MIN_LIMIT, Math.min(limit, MAX_LIMIT));
        // PageRequest.of(페이지 번호, 개수): 0번째 페이지(맨 앞)부터 safeLimit개
        return scoreRepository.findTopRankings(PageRequest.of(0, safeLimit));
    }

    // 닉네임 등록. 이미 있으면 기존 사용자를 그대로 돌려준다. (README: 이미 있는 닉네임이어도 성공)
    // 5단계 점수 등록에서도 "닉네임이 없으면 자동 등록"할 때 이 메서드를 다시 사용한다.
    //
    // ※ @Transactional을 일부러 붙이지 않았다.
    //   동시에 같은 닉네임 요청이 2개 오면, 둘 다 "없음"으로 확인한 뒤 둘 다 저장을 시도할 수 있다.
    //   그러면 DB의 UNIQUE 제약 때문에 한쪽 저장이 실패한다. 이때 실패한 쪽은 "이미 누가 만들었다"는 뜻이므로
    //   다시 조회해서 성공으로 처리한다.
    //   하나의 트랜잭션 안에서 저장이 실패하면 그 트랜잭션은 더 이상 쓸 수 없어서 다시 조회할 수 없다.
    //   그래서 조회·저장·재조회가 각각 따로(Repository 메서드마다 자체 트랜잭션) 실행되도록 했다.
    public User registerUser(String nickname) {
        // Optional.orElseGet(…): 값이 있으면 그 값을, 없으면 괄호 안의 함수를 실행한 결과를 돌려준다.
        // () -> createUser(nickname) : 매개변수 없이 createUser를 실행하는 람다식(짧게 쓴 함수)
        return userRepository.findByNickname(nickname)
                .orElseGet(() -> createUser(nickname));
    }

    private User createUser(String nickname) {
        try {
            return userRepository.save(new User(nickname));
        } catch (DataIntegrityViolationException e) {
            // UNIQUE 제약 위반 = 그 사이에 다른 요청이 같은 닉네임을 먼저 저장함 → 그 사용자를 다시 조회
            // orElseThrow(() -> e): 그래도 없으면(다른 종류의 DB 오류) 원래 예외를 그대로 던진다.
            return userRepository.findByNickname(nickname).orElseThrow(() -> e);
        }
    }
}
