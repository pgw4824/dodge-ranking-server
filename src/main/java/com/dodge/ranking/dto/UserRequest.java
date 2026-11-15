// [역할] 닉네임 등록 요청(POST /api/users)의 본문 JSON을 담는 DTO.
//        받는 JSON: {"nickname":"player1"}
//
// - DTO(Data Transfer Object): 요청·응답 데이터를 옮기는 용도의 객체. Entity(DB 테이블)와 분리해서
//   API 모양이 바뀌어도 DB 구조에 영향이 없게 한다.
// - record: Java 16부터 생긴 "데이터만 담는 클래스"를 짧게 쓰는 문법.
//   record UserRequest(String nickname) 한 줄로 아래가 자동으로 만들어진다.
//   · private final 필드 nickname  · 생성자  · 읽기 메서드 nickname()  · equals/hashCode/toString
//   Lombok과 달리 Java 기본 문법이라 숨겨진 코드가 없다.
// - Spring(Jackson 라이브러리)이 JSON의 "nickname" 키를 같은 이름의 필드에 넣어 준다.
package com.dodge.ranking.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

public record UserRequest(

        // 검증 어노테이션 (Controller의 @Valid가 있을 때 검사된다)
        // @NotNull : 값이 없으면(키가 없거나 null) 실패
        // @Pattern : 정규식에 맞지 않으면 실패. (null은 검사하지 않으므로 @NotNull과 함께 쓴다)
        @NotNull(message = NicknameRule.MESSAGE)
        @Pattern(regexp = NicknameRule.REGEX, message = NicknameRule.MESSAGE)
        String nickname
) {
    // compact 생성자: record의 생성자에 끼어들어 값을 손보는 문법. (매개변수 목록을 다시 쓰지 않음)
    // JSON → 객체로 바뀌는 순간 앞뒤 공백을 지우고, 그 다음에 @Pattern 검사가 실행된다.
    public UserRequest {
        nickname = NicknameRule.normalize(nickname);
    }
}
