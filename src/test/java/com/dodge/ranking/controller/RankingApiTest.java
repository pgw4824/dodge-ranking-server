// [역할] API 3개를 실제 HTTP 요청처럼 호출해서 상태 코드와 응답 JSON이 명세(Unity README)와 맞는지 확인하는 테스트.
//
// - 서버 전체(Controller → Service → Repository → DB)를 실행하되, DB는 테스트용 H2 메모리 DB를 쓴다.
//   (src/test/resources/application.yml 설정)
// - MockMvc: 실제로 8080 포트를 열지 않고, 가짜 HTTP 요청을 만들어 Controller에 바로 보내는 도구.
package com.dodge.ranking.controller;

import com.dodge.ranking.entity.User;
import com.dodge.ranking.repository.ScoreRepository;
import com.dodge.ranking.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// @SpringBootTest: 서버 전체 설정을 불러와서 테스트한다.
// @AutoConfigureMockMvc: MockMvc 객체를 자동으로 만들어 준다.
@SpringBootTest
@AutoConfigureMockMvc
class RankingApiTest {

    // @Autowired: Spring이 관리하는 객체(Bean)를 이 필드에 넣어 달라는 표시.
    // (테스트 클래스는 생성자 주입을 쓰기 어려워서 필드 주입을 사용한다)
    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ScoreRepository scoreRepository;

    // @BeforeEach: 각 테스트 메서드 실행 직전마다 실행된다.
    // 테스트끼리 데이터가 섞이지 않도록 매번 비운다. (scores가 users를 참조하므로 scores부터 삭제)
    @BeforeEach
    void cleanUp() {
        scoreRepository.deleteAll();
        userRepository.deleteAll();
    }

    // ===== POST /api/users =====

    @Test
    void 닉네임을_두번_등록해도_200이고_한줄만_저장된다() throws Exception {
        postJson("/api/users", "{\"nickname\":\"player1\"}").andExpect(status().isOk());
        postJson("/api/users", "{\"nickname\":\"player1\"}").andExpect(status().isOk());

        // assertThat(실제값).isEqualTo(기대값): 두 값이 다르면 테스트 실패
        assertThat(userRepository.count()).isEqualTo(1);
    }

    @Test
    void 닉네임_앞뒤_공백은_지우고_저장한다() throws Exception {
        postJson("/api/users", "{\"nickname\":\"  player1  \"}").andExpect(status().isOk());

        assertThat(userRepository.findByNickname("player1")).isPresent();
    }

    // @ParameterizedTest + @ValueSource: 같은 테스트를 여러 입력값으로 반복 실행한다.
    // 아래 5개 닉네임마다 테스트가 한 번씩 실행된다.
    @ParameterizedTest
    @ValueSource(strings = {"a", "abcdefghijklm", "ab!", "ab cd", "ㄱㄴ"})
    void 규칙에_맞지_않는_닉네임은_400(String nickname) throws Exception {
        postJson("/api/users", "{\"nickname\":\"" + nickname + "\"}")
                .andExpect(status().isBadRequest())
                // jsonPath("$.message"): 응답 JSON의 message 키가 있는지 확인 ($ = JSON 전체)
                .andExpect(jsonPath("$.message").exists());

        assertThat(userRepository.count()).isZero();
    }

    @Test
    void 깨진_JSON은_400() throws Exception {
        postJson("/api/users", "{\"nickname\": }").andExpect(status().isBadRequest());
    }

    // ===== POST /api/scores =====

    @Test
    void 등록되지_않은_닉네임으로_점수를_보내면_자동_등록_후_저장한다() throws Exception {
        postJson("/api/scores", "{\"nickname\":\"newbie\",\"score\":30}").andExpect(status().isOk());

        assertThat(userRepository.findByNickname("newbie")).isPresent();
        assertThat(scoreRepository.count()).isEqualTo(1);
    }

    @Test
    void 같은_사람의_점수는_판마다_따로_저장된다() throws Exception {
        postJson("/api/scores", "{\"nickname\":\"player1\",\"score\":120}").andExpect(status().isOk());
        postJson("/api/scores", "{\"nickname\":\"player1\",\"score\":250}").andExpect(status().isOk());

        assertThat(userRepository.count()).isEqualTo(1);
        assertThat(scoreRepository.count()).isEqualTo(2);
    }

    @Test
    void 음수_점수나_점수_없음은_400() throws Exception {
        postJson("/api/scores", "{\"nickname\":\"player1\",\"score\":-10}").andExpect(status().isBadRequest());
        postJson("/api/scores", "{\"nickname\":\"player1\"}").andExpect(status().isBadRequest());

        assertThat(scoreRepository.count()).isZero();
    }

    @Test
    void 최대_점수_36000까지는_저장하고_넘으면_400() throws Exception {
        // 경계값 테스트: 딱 36000은 통과, 1만 넘어도 거절되는지 확인
        postJson("/api/scores", "{\"nickname\":\"player1\",\"score\":36000}").andExpect(status().isOk());
        postJson("/api/scores", "{\"nickname\":\"player1\",\"score\":36001}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Score must be 36000 or less."));

        // 조작된 점수는 저장되지 않아서 기록은 1개만 남는다.
        assertThat(scoreRepository.count()).isEqualTo(1);
    }

    // ----- 점수 조작 검증 2단계: 플레이 시간 확인 -----

    @Test
    void 게임_시작_직후에_큰_점수를_보내면_400() throws Exception {
        // 게임 시작(닉네임 등록) 후 곧바로 1000점(100초 플레이 점수)을 보냄 → 조작으로 판단
        postJson("/api/users", "{\"nickname\":\"cheater\"}").andExpect(status().isOk());
        postJson("/api/scores", "{\"nickname\":\"cheater\",\"score\":1000}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Score is too high for the play time."));

        assertThat(scoreRepository.count()).isZero();
    }

    @Test
    void 플레이_시간_안의_점수는_저장하고_시작_기록을_지운다() throws Exception {
        startedSecondsAgo("player1", 10);   // 10초 전에 게임 시작 → 최대 10 × 10 + 50 = 150점

        postJson("/api/scores", "{\"nickname\":\"player1\",\"score\":150}").andExpect(status().isOk());

        assertThat(scoreRepository.count()).isEqualTo(1);
        // 한 번 쓴 시작 기록은 지워진다.
        assertThat(userRepository.findByNickname("player1").orElseThrow().getLastStartedAt()).isNull();
    }

    @Test
    void 플레이_시간보다_큰_점수는_400() throws Exception {
        startedSecondsAgo("player1", 10);   // 최대 150점인데 300점을 보냄

        postJson("/api/scores", "{\"nickname\":\"player1\",\"score\":300}").andExpect(status().isBadRequest());

        assertThat(scoreRepository.count()).isZero();
    }

    @Test
    void RESTART를_빨리_눌러_새_판_시작이_먼저_와도_이전_판_점수는_저장한다() throws Exception {
        startedSecondsAgo("player1", 100);   // 이전 판: 100초 전에 시작 → 최대 100 × 10 + 50 = 1050점

        // 이전 판 점수보다 새 판 시작 요청이 먼저 도착 → 시작 시각을 덮어쓰지 않아야 한다.
        postJson("/api/users", "{\"nickname\":\"player1\"}").andExpect(status().isOk());
        // 뒤늦게 도착한 이전 판 점수 → 100초 전 기준으로 검사되어 저장
        postJson("/api/scores", "{\"nickname\":\"player1\",\"score\":1000}").andExpect(status().isOk());

        assertThat(scoreRepository.count()).isEqualTo(1);
    }

    @Test
    void 한시간이_넘은_시작_기록은_새_시작_시각으로_바꾼다() throws Exception {
        startedSecondsAgo("player1", 3601);   // 점수가 끝내 오지 않은 오래된 기록

        postJson("/api/users", "{\"nickname\":\"player1\"}").andExpect(status().isOk());
        // 새 시작 시각(방금) 기준 → 1000점은 너무 높음
        postJson("/api/scores", "{\"nickname\":\"player1\",\"score\":1000}").andExpect(status().isBadRequest());

        assertThat(scoreRepository.count()).isZero();
    }

    @Test
    void 시작_기록이_없으면_최대_점수만_확인한다() throws Exception {
        // 서버가 꺼진 상태로 게임을 시작해서 시작 기록이 없는 경우 (README 시나리오 7) → 정상 저장
        postJson("/api/scores", "{\"nickname\":\"offline\",\"score\":5000}").andExpect(status().isOk());

        assertThat(scoreRepository.count()).isEqualTo(1);
    }

    // ===== GET /api/rankings =====

    @Test
    void 기록이_없으면_빈_목록을_돌려준다() throws Exception {
        mockMvc.perform(get("/api/rankings?limit=10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rankings").isArray())
                .andExpect(jsonPath("$.rankings").isEmpty());
    }

    @Test
    void 점수_높은_순_같은_점수는_먼저_기록한_순으로_limit개를_돌려준다() throws Exception {
        postJson("/api/scores", "{\"nickname\":\"player1\",\"score\":120}");
        postJson("/api/scores", "{\"nickname\":\"player2\",\"score\":980}");   // 980점 먼저 기록
        postJson("/api/scores", "{\"nickname\":\"player3\",\"score\":1250}");
        postJson("/api/scores", "{\"nickname\":\"player1\",\"score\":980}");   // 980점 나중 기록

        mockMvc.perform(get("/api/rankings?limit=3"))
                .andExpect(status().isOk())
                // $.rankings.length(): 배열 길이. $.rankings[0].nickname: 첫 번째 항목의 nickname
                .andExpect(jsonPath("$.rankings.length()").value(3))
                .andExpect(jsonPath("$.rankings[0].nickname").value("player3"))
                .andExpect(jsonPath("$.rankings[0].score").value(1250))
                .andExpect(jsonPath("$.rankings[1].nickname").value("player2"))
                .andExpect(jsonPath("$.rankings[2].nickname").value("player1"))
                .andExpect(jsonPath("$.rankings[2].score").value(980));
    }

    @Test
    void limit을_생략하면_10개_범위를_벗어나면_1에서_100으로_맞춘다() throws Exception {
        for (int i = 1; i <= 12; i++) {
            postJson("/api/scores", "{\"nickname\":\"user" + i + "\",\"score\":" + i + "}");
        }

        mockMvc.perform(get("/api/rankings")).andExpect(jsonPath("$.rankings.length()").value(10));
        mockMvc.perform(get("/api/rankings?limit=0")).andExpect(jsonPath("$.rankings.length()").value(1));
        mockMvc.perform(get("/api/rankings?limit=500")).andExpect(jsonPath("$.rankings.length()").value(12));
    }

    @Test
    void limit이_숫자가_아니면_400() throws Exception {
        mockMvc.perform(get("/api/rankings?limit=abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Invalid parameter: limit"));
    }

    // "몇 초 전에 게임을 시작한 사용자"를 DB에 바로 만들어 두는 도우미 메서드
    // (테스트에서 실제로 10초를 기다릴 수 없어서, 시작 시각을 과거로 넣어 둔다)
    private void startedSecondsAgo(String nickname, int seconds) {
        User user = new User(nickname);
        user.markGameStarted(LocalDateTime.now().minusSeconds(seconds));
        userRepository.save(user);
    }

    // JSON 본문으로 POST 요청을 보내는 도우미 메서드 (테스트마다 같은 코드를 반복하지 않으려고 만듦)
    private ResultActions postJson(String url, String json) throws Exception {
        return mockMvc.perform(post(url).contentType(MediaType.APPLICATION_JSON).content(json));
    }
}
