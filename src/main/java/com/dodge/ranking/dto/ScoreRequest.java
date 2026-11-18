// [역할] 점수 등록 요청(POST /api/scores)의 본문 JSON을 담는 DTO.
//        받는 JSON: {"nickname":"player1","score":120}
//
// - record, compact 생성자, 검증 어노테이션 설명은 UserRequest 참고.
// - 닉네임 규칙은 UserRequest와 같은 NicknameRule을 사용한다.
package com.dodge.ranking.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

public record ScoreRequest(

        @NotNull(message = NicknameRule.MESSAGE)
        @Pattern(regexp = NicknameRule.REGEX, message = NicknameRule.MESSAGE)
        String nickname,

        // int가 아니라 Integer(객체형)를 쓴 이유:
        // int는 JSON에 score가 없으면 조용히 0이 들어가서 "0점 기록"이 저장돼 버린다.
        // Integer는 값이 없으면 null이 되므로 @NotNull로 "점수 없음"을 오류로 잡을 수 있다.
        // @Min(0): 0보다 작은 점수는 거절한다.
        // @Max(36000): 36000보다 큰 점수는 거절한다. (점수 조작 검증 1단계)
        //   게임은 1초 버틸 때마다 10점이 오른다. (Unity ScoreManager의 pointsPerSecond = 10)
        //   36000점 = 1시간 동안 한 번도 안 맞고 버틴 점수. 운석이 점점 빨라져서 실제로는 나올 수 없는 값이다.
        //   → 요청을 직접 만들어 {"score":99999999} 같은 점수를 보내도 랭킹에 올라가지 않는다.
        @NotNull(message = "Score is required.")
        @Min(value = 0, message = "Score must be 0 or greater.")
        @Max(value = 36000, message = "Score must be 36000 or less.")
        Integer score
) {
    public ScoreRequest {
        nickname = NicknameRule.normalize(nickname);
    }
}
