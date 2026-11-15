// [역할] 랭킹 한 줄(닉네임 + 점수)을 담는 DTO.
//        JSON 모양: {"nickname":"player1","score":120}
//
// - Unity의 RankingEntry 클래스(public string nickname; public int score;)와 필드 이름이 같아야
//   Unity의 JsonUtility가 값을 읽을 수 있다.
// - record 문법 설명은 UserRequest 참고.
package com.dodge.ranking.dto;

public record RankingEntry(String nickname, int score) {
}
