// [역할] 가장 기본적인 테스트. 서버 설정(Spring 컨텍스트)이 오류 없이 만들어지는지만 확인한다.
//        설정 파일 오타나 Bean 생성 오류가 있으면 이 테스트가 실패한다.
package com.dodge.ranking;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

// @SpringBootTest: 테스트할 때 실제 서버처럼 Spring 전체 설정을 불러온다.
@SpringBootTest
class RankingServerApplicationTests {

	// @Test: JUnit에게 "이 메서드는 테스트야"라고 알려 준다.
	// 내용이 비어 있어도, 위에서 Spring 설정을 불러오다 실패하면 테스트가 실패한다.
	@Test
	void contextLoads() {
	}
}
