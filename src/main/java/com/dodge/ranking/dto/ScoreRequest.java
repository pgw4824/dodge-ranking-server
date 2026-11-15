// [역할] 점수 등록 요청(POST /api/scores)의 본문 JSON을 담는 DTO.
//        받는 JSON: {"nickname":"player1","score":120}
//
// - record, compact 생성자, 검증 어노테이션 설명은 UserRequest 참고.
// - 닉네임 규칙은 UserRequest와 같은 NicknameRule을 사용한다.
package com.dodge.ranking.dto;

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
        @NotNull(message = "Score is required.")
        @Min(value = 0, message = "Score must be 0 or greater.")
        Integer score
) {
    public ScoreRequest {
        nickname = NicknameRule.normalize(nickname);
    }
}
