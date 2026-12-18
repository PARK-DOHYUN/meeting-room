package io.github.pdh.meeting_room.web;

import io.github.pdh.meeting_room.member.MemberService;
import io.github.pdh.meeting_room.member.dto.MemberRequest;
import io.github.pdh.meeting_room.room.RoomService;
import io.github.pdh.meeting_room.room.dto.RoomRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultHandlers.print;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// 컨트롤러 테스트: 진짜 HTTP처럼 요청을 보내고, 상태 코드와 응답 JSON을 확인
@SpringBootTest
@AutoConfigureMockMvc   // MockMvc를 만들어서 주입받을 수 있게 해 줌 (Boot 4 위치: boot.webmvc.test.autoconfigure)
@Transactional          // 테스트가 끝나면 롤백 (서비스 테스트와 같음)
class ApiMockMvcTest {

    // 예약 만들기(T4: 미래, 14일 이내)를 통과하려고 "지금"을 12-14 09:00으로 고정
    @TestConfiguration
    static class FixedClockConfig {
        @Bean
        @Primary
        Clock fixedClock() {
            ZoneId seoul = ZoneId.of("Asia/Seoul");
            return Clock.fixed(LocalDateTime.of(2026, 12, 14, 9, 0).atZone(seoul).toInstant(), seoul);
        }
    }

    @Autowired MockMvc mockMvc;          // 가짜 HTTP 요청을 보내는 도구
    @Autowired MemberService memberService;
    @Autowired RoomService roomService;

    Long organizerId;
    Long member2Id;
    Long roomId;

    // 준비 데이터는 서비스로 바로 만듦 (이 테스트의 관심사는 "예약 API"라서)
    @BeforeEach
    void setUp() {
        organizerId = memberService.create(new MemberRequest("주최자", "org@test.com")).id();
        member2Id = memberService.create(new MemberRequest("회원2", "m2@test.com")).id();
        roomId = roomService.create(new RoomRequest("A실", 4, 1)).id();
    }

    @Test
    @DisplayName("예약 만들기 정상 → 201, 참석자 2명(주최자 포함)")
    void createReservation_success() throws Exception {
        // 보낼 JSON 본문 (""" 텍스트 블록: 여러 줄 문자열)
        String body = """
                {
                  "roomId": %d,
                  "organizerId": %d,
                  "title": "주간 회의",
                  "startAt": "2026-12-21T10:00:00",
                  "endAt": "2026-12-21T11:00:00",
                  "participantIds": [%d]
                }
                """.formatted(roomId, organizerId, member2Id);   // %d 자리에 id를 차례로 넣음

        mockMvc.perform(post("/api/reservations")              // 이 주소로 POST
                        .contentType(MediaType.APPLICATION_JSON)  // 본문이 JSON이라고 알려 줌
                        .content(body))                           // 본문
                .andDo(print())                                   // 요청·응답을 콘솔에 출력 (확인용)
                .andExpect(status().isCreated())                  // 201
                .andExpect(jsonPath("$.title").value("주간 회의"))
                .andExpect(jsonPath("$.status").value("RESERVED"))
                .andExpect(jsonPath("$.participants", hasSize(2)));   // 참석자 배열 길이 2
    }

    @Test
    @DisplayName("예약 만들기에 title 없이 요청 → 400, C001, errors에 title")
    void createReservation_withoutTitle() throws Exception {
        // title 줄이 없음
        String body = """
                {
                  "roomId": %d,
                  "organizerId": %d,
                  "startAt": "2026-12-21T10:00:00",
                  "endAt": "2026-12-21T11:00:00"
                }
                """.formatted(roomId, organizerId);

        mockMvc.perform(post("/api/reservations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andDo(print())
                .andExpect(status().isBadRequest())                          // 400
                .andExpect(jsonPath("$.code").value("C001"))                 // @Valid 실패 코드
                .andExpect(jsonPath("$.errors[*].field", hasItem("title")));  // errors 중에 field가 title인 게 있음
    }

    @Test
    @DisplayName("통계에 from 없이 요청 → 400, C004 (500 아님)")
    void stats_withoutFrom() throws Exception {
        mockMvc.perform(get("/api/stats/rooms")
                        .param("to", "2026-12-31"))       // 쿼리 파라미터: ?to=2026-12-31 (from은 일부러 뺌)
                .andDo(print())
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("C004"));
    }
}