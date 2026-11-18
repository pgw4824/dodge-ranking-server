// [역할] HTTP 요청을 받는 Controller. URL과 메서드를 연결하고, 요청 JSON을 검사한 뒤 Service에 일을 맡긴다.
//
// - API 목록 (Unity README 명세)
//   POST /api/users     닉네임 등록   ← 4단계
//   POST /api/scores    점수 등록     ← 5단계
//   GET  /api/rankings  랭킹 조회     ← 6단계
package com.dodge.ranking.controller;

import com.dodge.ranking.dto.RankingResponse;
import com.dodge.ranking.dto.ScoreRequest;
import com.dodge.ranking.dto.UserRequest;
import com.dodge.ranking.service.RankingService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

// @RestController: 이 클래스는 HTTP 요청을 처리하고, 메서드가 돌려준 객체를 JSON으로 바꿔 응답한다.
// @RequestMapping("/api"): 이 클래스의 모든 주소 앞에 /api 가 붙는다.
@RestController
@RequestMapping("/api")
public class RankingController {

    private final RankingService rankingService;

    // 생성자 주입 (RankingService 설명 참고)
    public RankingController(RankingService rankingService) {
        this.rankingService = rankingService;
    }

    // POST /api/users : 닉네임 등록
    // - @PostMapping("/users"): POST 방식의 /api/users 요청을 이 메서드가 처리한다.
    // - @RequestBody: 요청 본문 JSON을 UserRequest 객체로 바꿔서 받는다.
    // - @Valid: UserRequest에 붙은 검증(@NotNull, @Pattern)을 실행한다.
    //           실패하면 이 메서드는 실행되지 않고 예외가 발생 → GlobalExceptionHandler가 400으로 응답한다.
    // - ResponseEntity<Void>: 상태 코드만 정하고 본문은 없는 응답. ok() = 200 OK
    //   (Unity는 2xx면 성공으로 처리하므로 본문이 필요 없다)
    // - Unity는 게임을 시작할 때마다 이 요청을 보낸다. 그래서 닉네임 등록과 함께 "게임 시작 시각"도 기록한다.
    @PostMapping("/users")
    public ResponseEntity<Void> registerUser(@Valid @RequestBody UserRequest request) {
        rankingService.startGame(request.nickname());
        return ResponseEntity.ok().build();
    }

    // POST /api/scores : 점수 등록
    // - 검사(@Valid) 통과 후 Service에 맡긴다. 닉네임이 없으면 Service가 자동으로 등록한다.
    // - 성공하면 200 OK (본문 없음)
    @PostMapping("/scores")
    public ResponseEntity<Void> submitScore(@Valid @RequestBody ScoreRequest request) {
        rankingService.submitScore(request.nickname(), request.score());
        return ResponseEntity.ok().build();
    }

    // GET /api/rankings?limit=10 : 랭킹 조회
    // - @GetMapping("/rankings"): GET 방식의 /api/rankings 요청을 처리한다.
    // - @RequestParam: 주소의 ?limit=10 부분(쿼리 파라미터)을 int limit으로 받는다.
    //   defaultValue = "10": ?limit= 이 없으면 10을 쓴다.
    //   숫자가 아닌 값(?limit=abc)이면 예외 → GlobalExceptionHandler가 400으로 응답한다.
    // - RankingResponse를 돌려주면 Spring이 {"rankings":[...]} JSON으로 바꿔 200 OK로 응답한다.
    @GetMapping("/rankings")
    public RankingResponse getRankings(@RequestParam(defaultValue = "10") int limit) {
        return new RankingResponse(rankingService.getTopRankings(limit));
    }
}
