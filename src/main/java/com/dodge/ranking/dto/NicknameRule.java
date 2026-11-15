// [역할] 닉네임 규칙(2~12자, 한글·영문·숫자만)을 한 곳에 모아 둔 상수 클래스.
//
// - 닉네임 등록(UserRequest)과 점수 등록(ScoreRequest)이 같은 규칙을 쓰므로, 규칙을 바꿀 때 여기만 고치면 된다.
// - Unity의 PlayerSession.TrySetNickname과 같은 규칙이다. (a-z, A-Z, 0-9, '가'~'힣')
package com.dodge.ranking.dto;

// final class + private 생성자: 상속도, 객체 생성도 못 하게 막는다. (상수만 담는 용도)
public final class NicknameRule {

    // 정규식(Regular Expression): 문자열 모양을 검사하는 패턴
    // ^ … $        : 문자열 처음부터 끝까지 전체가 이 패턴이어야 한다.
    // [a-zA-Z0-9가-힣] : 영문 소문자, 대문자, 숫자, 완성형 한글 중 한 글자
    // {2,12}       : 위 글자가 2개 이상 12개 이하
    // static final : 바뀌지 않는 상수. 어노테이션(@Pattern) 안에는 이런 상수만 넣을 수 있다.
    public static final String REGEX = "^[a-zA-Z0-9가-힣]{2,12}$";

    // 규칙 위반 시 응답 메시지. Unity 화면 문구와 맞춰 영어로 작성했다.
    public static final String MESSAGE = "Nickname must be 2-12 characters (Korean, English letters, numbers only).";

    private NicknameRule() {
    }

    // 앞뒤 공백을 지운다. Unity도 Trim() 후 검사하므로 똑같이 맞춘다. null은 그대로 둔다(@NotNull이 잡음).
    public static String normalize(String nickname) {
        return nickname == null ? null : nickname.strip();
    }
}
