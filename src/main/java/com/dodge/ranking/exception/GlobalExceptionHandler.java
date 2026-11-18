// [역할] Controller에서 발생한 예외를 한 곳에서 받아, 알맞은 상태 코드와 {"message":"..."} JSON으로 바꿔 응답한다.
//
// - 이 클래스가 없으면 Spring 기본 오류 응답(긴 JSON, 내부 정보 포함)이 나간다.
// - Controller마다 try-catch를 쓰지 않아도 되므로 Controller 코드가 깔끔해진다.
package com.dodge.ranking.exception;

import com.dodge.ranking.dto.ErrorResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

// @RestControllerAdvice: 모든 @RestController에서 던져진 예외를 가로채서 처리하는 클래스라는 표시.
@RestControllerAdvice
public class GlobalExceptionHandler {

    // @ExceptionHandler(예외 클래스): 이 종류의 예외가 발생하면 이 메서드가 실행된다.
    //
    // MethodArgumentNotValidException: @Valid 검사에 실패했을 때 발생 (예: 닉네임 규칙 위반)
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleValidation(MethodArgumentNotValidException e) {
        // 실패한 항목 중 첫 번째의 메시지를 꺼낸다. (예: NicknameRule.MESSAGE)
        FieldError error = e.getBindingResult().getFieldError();
        String message = (error != null) ? error.getDefaultMessage() : "Invalid request.";
        // badRequest() = 400 Bad Request
        return ResponseEntity.badRequest().body(new ErrorResponse(message));
    }

    // HttpMessageNotReadableException: 본문이 없거나, JSON 문법이 틀렸거나, 타입이 맞지 않을 때 발생
    // 예) {"nickname": } 처럼 깨진 JSON, 본문 없이 요청
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponse> handleUnreadable(HttpMessageNotReadableException e) {
        return ResponseEntity.badRequest().body(new ErrorResponse("Invalid JSON body."));
    }

    // InvalidScoreException: 플레이한 시간에 비해 점수가 너무 높을 때 RankingService가 던진다. (점수 조작 의심)
    @ExceptionHandler(InvalidScoreException.class)
    public ResponseEntity<ErrorResponse> handleInvalidScore(InvalidScoreException e) {
        return ResponseEntity.badRequest().body(new ErrorResponse(e.getMessage()));
    }

    // MethodArgumentTypeMismatchException: 주소의 값이 타입에 맞지 않을 때 발생
    // 예) GET /api/rankings?limit=abc  (int에 "abc"를 넣을 수 없음)
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErrorResponse> handleTypeMismatch(MethodArgumentTypeMismatchException e) {
        // e.getName(): 문제가 된 파라미터 이름 (예: limit)
        return ResponseEntity.badRequest().body(new ErrorResponse("Invalid parameter: " + e.getName()));
    }
}
