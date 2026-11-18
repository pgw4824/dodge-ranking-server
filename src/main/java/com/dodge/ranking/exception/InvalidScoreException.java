// [역할] 플레이한 시간에 비해 점수가 너무 높을 때 Service가 던지는 예외. (점수 조작 검증 2단계)
//
// - GlobalExceptionHandler가 이 예외를 받아 400 Bad Request + {"message":"..."}로 응답한다.
// - RuntimeException을 상속한 이유: 메서드마다 "throws InvalidScoreException"을 적지 않아도 던질 수 있다.
//   (Controller → GlobalExceptionHandler까지 자동으로 전달된다)
package com.dodge.ranking.exception;

public class InvalidScoreException extends RuntimeException {

    public InvalidScoreException(String message) {
        // super(message): 부모(RuntimeException)에 메시지를 넘긴다. 나중에 getMessage()로 꺼낼 수 있다.
        super(message);
    }
}
