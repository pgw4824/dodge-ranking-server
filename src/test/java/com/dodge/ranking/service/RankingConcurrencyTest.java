// [역할] 같은 닉네임 등록 요청이 "정말 동시에" 여러 개 와도 모두 성공하고, DB에는 한 줄만 저장되는지 확인하는 테스트.
//
// - 실제 DB(H2)와 실제 Service를 사용한다. (가짜 객체 없음)
// - 스레드(Thread): 프로그램 안에서 동시에 실행되는 작업 흐름. 여러 사용자의 요청이 동시에 들어오는 상황을 흉내 낸다.
// - 충돌이 "반드시" 일어나는 상황은 RankingServiceTest(Mockito)에서 따로 확인하고,
//   여기서는 실제 DB에서 최종 결과(모두 성공, 한 줄만 저장)가 맞는지 확인한다.
package com.dodge.ranking.service;

import com.dodge.ranking.repository.ScoreRepository;
import com.dodge.ranking.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
class RankingConcurrencyTest {

    private static final int THREAD_COUNT = 20;

    @Autowired
    private RankingService rankingService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ScoreRepository scoreRepository;

    @BeforeEach
    void cleanUp() {
        scoreRepository.deleteAll();
        userRepository.deleteAll();
    }

    @Test
    void 같은_닉네임을_동시에_20번_등록해도_모두_성공하고_한줄만_저장된다() throws Exception {
        // ExecutorService: 스레드 여러 개를 만들어 작업을 나눠 실행해 주는 도구 (스레드 20개)
        ExecutorService executor = Executors.newFixedThreadPool(THREAD_COUNT);
        // CountDownLatch(1): "출발 신호". 모든 스레드가 await()에서 기다리다가 countDown() 순간 동시에 출발한다.
        CountDownLatch startSignal = new CountDownLatch(1);
        // Future: 다른 스레드에서 실행 중인 작업의 결과(또는 예외)를 나중에 받아 오는 상자
        List<Future<?>> results = new ArrayList<>();

        for (int i = 0; i < THREAD_COUNT; i++) {
            results.add(executor.submit(() -> {
                startSignal.await();                 // 출발 신호를 기다림
                rankingService.registerUser("race");
                return null;
            }));
        }
        startSignal.countDown();                     // 20개 스레드 동시 출발

        // future.get(): 작업이 끝날 때까지 기다린다. 작업 중 예외가 났다면 여기서 예외가 나서 테스트가 실패한다.
        for (Future<?> result : results) {
            result.get();
        }
        executor.shutdown();

        assertThat(userRepository.count()).isEqualTo(1);
    }
}
