// [역할] HTTP 요청을 받는 Controller. URL과 메서드를 연결하고, 요청 JSON을 검사한 뒤 Service에 일을 맡긴다.
//
// - API 목록 (Unity README 명세)
//   POST /api/users     닉네임 등록   ← 4단계
//   POST /api/scores    점수 등록     ← 5단계
//   GET  /api/rankings  랭킹 조회     ← 6단계에서 추가
package com.dodge.ranking.controller;

import com.dodge.ranking.dto.ScoreRequest;
import com.dodge.ranking.dto.UserRequest;
import com.dodge.ranking.service.RankingService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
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
    @PostMapping("/users")
    public ResponseEntity<Void> registerUser(@Valid @RequestBody UserRequest request) {
        rankingService.registerUser(request.nickname());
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
}
