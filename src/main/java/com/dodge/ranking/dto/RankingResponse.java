// [역할] 랭킹 조회(GET /api/rankings) 응답 JSON을 담는 DTO.
//        보내는 JSON: {"rankings":[{"nickname":"player1","score":1250}, ...]}
//
// - 배열을 바로 보내지 않고 "rankings"로 한 번 감싼 이유:
//   Unity의 JsonUtility는 [ ... ] 처럼 배열로 시작하는 JSON을 바로 읽지 못한다. (Unity README 명세)
package com.dodge.ranking.dto;

import java.util.List;

public record RankingResponse(List<RankingEntry> rankings) {
}
