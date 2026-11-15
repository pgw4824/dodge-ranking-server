// [역할] 오류 응답 본문 JSON을 담는 DTO.
//        보내는 JSON: {"message":"Nickname must be 2-12 characters ..."}
//
// - Unity는 상태 코드(4xx)만 보고 실패로 처리하고, 이 메시지는 사람이 디버깅할 때 본다.
// - record 문법 설명은 UserRequest 참고.
package com.dodge.ranking.dto;

public record ErrorResponse(String message) {
}
