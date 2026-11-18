// [역할] 랭킹 서버의 핵심 규칙을 처리하는 Service. (닉네임 등록, 점수 등록, 랭킹 조회)
//
// - Controller는 "HTTP 요청을 받고 응답하는 일"만, Service는 "실제 규칙 처리"만, Repository는 "DB 접근"만 맡는다.
//   이렇게 역할을 나누면(계층 구조) 각 부분을 따로 이해하고 테스트하기 쉽다.
package com.dodge.ranking.service;

import com.dodge.ranking.dto.RankingEntry;
import com.dodge.ranking.entity.Score;
import com.dodge.ranking.entity.User;
import com.dodge.ranking.exception.InvalidScoreException;
import com.dodge.ranking.repository.ScoreRepository;
import com.dodge.ranking.repository.UserRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;

// @Service: 이 클래스를 Service 역할의 Bean(Spring이 만들고 관리하는 객체)으로 등록한다.
//           Controller에서 new 없이 받아서 쓸 수 있게 된다.
@Service
public class RankingService {

    // 랭킹 조회 개수 범위. 너무 큰 값(예: limit=1000000)으로 DB에 부담을 주는 것을 막는다.
    private static final int MIN_LIMIT = 1;
    private static final int MAX_LIMIT = 100;

    // 점수 조작 검증 2단계에서 쓰는 값 (checkPlayTime 설명 참고)
    private static final int POINTS_PER_SECOND = 10;   // Unity ScoreManager의 pointsPerSecond와 같아야 한다.
    private static final int EXTRA_SCORE = 50;         // 네트워크 지연을 고려한 여유 점수 (5초 × 10점)
    // 시작 기록을 "버려진 기록"으로 볼 시간. 1시간 = 최대 점수 36000점을 내는 데 걸리는 시간 (startGame 설명 참고)
    private static final Duration START_EXPIRE_TIME = Duration.ofHours(1);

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
        checkPlayTime(user, score);   // 너무 높으면 여기서 예외 → 아래 저장은 실행되지 않는다.
        scoreRepository.save(new Score(user, score));

        // 확인에 쓴 시작 기록을 지운다. → 한 번 시작해 놓고 점수를 여러 번 보내는 것을 막는다.
        if (user.getLastStartedAt() != null) {
            user.clearGameStart();
            userRepository.save(user);
        }
    }

    // 게임 시작. POST /api/users가 들어올 때마다 실행된다. (Unity는 게임을 시작할 때마다 이 요청을 보냄)
    // 닉네임을 등록(이미 있으면 그대로 사용)하고, 지금 시각을 "게임 시작 시각"으로 기록한다.
    //
    // ※ 시작 기록이 이미 남아 있으면 덮어쓰지 않는다.
    //   남아 있다 = 이전 판의 점수가 아직 도착하지 않았다는 뜻이다.
    //   예) 게임 오버 → 점수 요청이 느리게 가는 중 → RESTART를 바로 누름 → 새 판 시작 요청이 먼저 도착
    //   이때 시작 시각을 "방금"으로 덮어쓰면, 뒤늦게 도착한 이전 판 점수가 "너무 높다"고 거절된다.
    //   그래서 이전 시작 시각을 그대로 두고, 이전 판 점수가 그 시각을 기준으로 검사받게 한다.
    //   (그 점수가 기록을 지우므로, 새 판 점수는 시작 기록 없이 최대 점수 36000만 확인된다)
    // ※ 단, 1시간이 넘은 기록은 점수가 끝내 오지 않은 버려진 기록이므로 지금 시각으로 바꾼다.
    //   (1시간 넘게 플레이하면 어차피 최대 점수 36000을 넘으므로, 그보다 오래 기다릴 이유가 없다)
    public void startGame(String nickname) {
        User user = registerUser(nickname);
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime startedAt = user.getLastStartedAt();
        boolean hasRecentStart = startedAt != null
                && Duration.between(startedAt, now).compareTo(START_EXPIRE_TIME) < 0;
        if (hasRecentStart) {
            return;   // 이전 판 점수를 기다리는 중 → 기존 시작 시각 유지
        }
        user.markGameStarted(now);
        // save: 이미 DB에 있는 User(id가 있음)를 넘기면 INSERT가 아니라 UPDATE가 실행된다.
        userRepository.save(user);
    }

    // 점수 조작 검증 2단계: 게임을 시작한 뒤 흐른 시간 동안 낼 수 있는 점수인지 확인한다.
    //
    // - 게임은 1초에 10점이 오른다. → 최대 점수 = 흐른 시간(초) × 10 + 여유 점수
    // - 여유 점수(50점 = 5초)를 두는 이유: 서버는 "요청이 도착한 시각"만 알 수 있다.
    //   게임 시작 요청이 네트워크 때문에 늦게 도착하면, 실제 플레이 시간보다 짧게 계산될 수 있다.
    //   (Unity 요청 제한 시간이 5초라서 5초만큼 여유를 줬다)
    // - 시작 기록이 없으면(null) 이 확인은 건너뛰고 1단계의 최대 점수(36000) 검사만 적용된다.
    //   예) 서버가 꺼진 상태로 게임을 시작 → 게임 중에 서버를 켬 → 점수만 도착 (README 시나리오 7)
    //   이 경우까지 거절하면 정상적으로 플레이한 점수가 사라지므로 받아 준다.
    private void checkPlayTime(User user, int score) {
        LocalDateTime startedAt = user.getLastStartedAt();
        if (startedAt == null) {
            return;
        }
        // Duration.between(시작, 끝): 두 시각 사이의 시간. toMillis(): 밀리초(1/1000초)로 바꾼다.
        long playedMillis = Duration.between(startedAt, LocalDateTime.now()).toMillis();
        // 1000밀리초에 10점 → 밀리초 × 10 / 1000
        long maxScore = playedMillis * POINTS_PER_SECOND / 1000 + EXTRA_SCORE;
        if (score > maxScore) {
            throw new InvalidScoreException("Score is too high for the play time.");
        }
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
