package io.github.pdh.meeting_room.global.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;
import java.time.ZoneId;

// 무엇: 스프링 설정 클래스. 여기서 @Bean으로 만든 객체를 스프링이 관리하고 필요한 곳에 주입해 줌
// 왜: 내가 만든 클래스가 아닌 것(Clock은 Java 기본 클래스)은 @Service처럼 붙일 곳이 없어서, 설정 클래스에서 직접 만들어 등록함
@Configuration
public class ClockConfig {

    // 무엇: "한국 시간 기준 실제 시계"를 빈으로 등록
    // 왜 한국 시간을 직접 지정: 서버 컴퓨터의 시간대 설정에 따라 결과가 달라지지 않게 (나중에 클라우드 서버는 보통 UTC)
    @Bean
    public Clock clock() {
        return Clock.system(ZoneId.of("Asia/Seoul"));
    }
}