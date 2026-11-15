// [역할] RankingService.registerUser의 분기(이미 있음 / 새로 저장 / 동시 등록 충돌)를 하나씩 확인하는 단위 테스트.
//
// - 단위 테스트: DB나 Spring 없이 이 클래스 하나만 떼어서 테스트한다. 그래서 매우 빠르다.
// - Mockito: 진짜 Repository 대신 "가짜(Mock) Repository"를 만들어, 원하는 결과를 돌려주게 조종하는 도구.
//   → 실제로는 만들기 어려운 상황(두 요청이 동시에 저장해서 UNIQUE 제약 충돌)도 정확히 만들어 볼 수 있다.
package com.dodge.ranking.service;

import com.dodge.ranking.entity.User;
import com.dodge.ranking.repository.ScoreRepository;
import com.dodge.ranking.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

// @ExtendWith(MockitoExtension.class): 이 테스트에서 Mockito 어노테이션(@Mock, @InjectMocks)을 쓰겠다는 표시
@ExtendWith(MockitoExtension.class)
class RankingServiceTest {

    // @Mock: 가짜 객체를 만든다. 따로 정하지 않은 메서드는 아무것도 하지 않고 빈 값(null, Optional.empty 등)을 돌려준다.
    @Mock
    private UserRepository userRepository;

    @Mock
    private ScoreRepository scoreRepository;

    // @InjectMocks: 진짜 RankingService를 만들면서, 위의 가짜 객체들을 생성자에 넣어 준다.
    @InjectMocks
    private RankingService rankingService;

    @Test
    void 이미_있는_닉네임이면_저장하지_않고_기존_사용자를_돌려준다() {
        User existing = new User("player1");
        // when(…).thenReturn(…): "이 메서드가 호출되면 이 값을 돌려줘"라고 가짜 객체를 조종한다.
        when(userRepository.findByNickname("player1")).thenReturn(Optional.of(existing));

        User result = rankingService.registerUser("player1");

        assertThat(result).isSameAs(existing);
        // verify(가짜, never()).save(…): save가 한 번도 호출되지 않았는지 확인
        verify(userRepository, never()).save(any());
    }

    @Test
    void 없는_닉네임이면_새로_저장한다() {
        when(userRepository.findByNickname("newbie")).thenReturn(Optional.empty());
        // any(User.class): 어떤 User가 들어와도. thenAnswer: 받은 값을 그대로 돌려준다(저장된 척).
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));

        User result = rankingService.registerUser("newbie");

        assertThat(result.getNickname()).isEqualTo("newbie");
        verify(userRepository).save(any(User.class));
    }

    @Test
    void 동시_등록으로_UNIQUE_충돌이_나면_다시_조회해서_성공_처리한다() {
        User createdByOther = new User("race");
        // 상황 재현: 처음 조회할 땐 없음 → 저장하려는 순간 다른 요청이 먼저 저장해서 충돌 → 다시 조회하면 있음
        // thenReturn(A, B): 첫 번째 호출엔 A, 두 번째 호출엔 B를 돌려준다.
        when(userRepository.findByNickname("race"))
                .thenReturn(Optional.empty(), Optional.of(createdByOther));
        // thenThrow: 호출되면 이 예외를 던진다. (UNIQUE 제약 위반 시 Spring이 던지는 예외)
        when(userRepository.save(any(User.class)))
                .thenThrow(new DataIntegrityViolationException("Duplicate entry 'race'"));

        User result = rankingService.registerUser("race");

        assertThat(result).isSameAs(createdByOther);
    }

    @Test
    void 충돌_후_다시_조회해도_없으면_원래_예외를_그대로_던진다() {
        // 닉네임 중복이 아닌 다른 DB 오류인 경우 → 성공으로 숨기지 않고 오류를 알린다.
        DataIntegrityViolationException dbError = new DataIntegrityViolationException("other error");
        when(userRepository.findByNickname("broken")).thenReturn(Optional.empty());
        when(userRepository.save(any(User.class))).thenThrow(dbError);

        // assertThatThrownBy(() -> 코드): 이 코드가 예외를 던지는지 확인
        assertThatThrownBy(() -> rankingService.registerUser("broken")).isSameAs(dbError);
    }
}
