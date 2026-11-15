// [역할] 랭킹 서버의 시작점. main 메서드를 실행하면 내장 웹 서버(Tomcat)가 켜지고 8080 포트에서 요청을 기다린다.
//
// - package: 이 파일이 속한 폴더(패키지). Spring은 이 패키지와 그 아래 패키지(controller, service 등)만 찾아본다.
//   그래서 이 클래스는 항상 가장 위쪽 패키지(com.dodge.ranking)에 둔다.
package com.dodge.ranking;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

// @SpringBootApplication (어노테이션: 클래스나 메서드에 붙여 "이건 이런 역할이야"라고 Spring에 알려 주는 표시)
//  아래 3가지를 한 번에 켜는 어노테이션이다.
//  1) @Configuration       : 이 클래스가 설정 파일 역할을 한다.
//  2) @EnableAutoConfiguration : 추가한 라이브러리를 보고 필요한 설정을 자동으로 해 준다.
//                            예) spring-boot-starter-web이 있으면 → Tomcat 서버와 JSON 변환기를 자동 설정
//  3) @ComponentScan       : 이 패키지 아래에서 @RestController, @Service 등이 붙은 클래스를 찾아
//                            객체(Bean)로 만들어 관리한다.
@SpringBootApplication
public class RankingServerApplication {

	public static void main(String[] args) {
		// Spring 애플리케이션을 실행한다. (설정 읽기 → Bean 생성 → 웹 서버 시작)
		SpringApplication.run(RankingServerApplication.class, args);
	}
}
