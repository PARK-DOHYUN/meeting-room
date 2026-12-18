package io.github.pdh.meeting_room.stats;

import io.github.pdh.meeting_room.global.exception.BusinessException;
import io.github.pdh.meeting_room.global.exception.ErrorCode;
import io.github.pdh.meeting_room.member.MemberService;
import io.github.pdh.meeting_room.member.dto.MemberRequest;
import io.github.pdh.meeting_room.reservation.ReservationService;
import io.github.pdh.meeting_room.reservation.dto.ReservationRequest;
import io.github.pdh.meeting_room.room.RoomService;
import io.github.pdh.meeting_room.room.dto.RoomRequest;
import io.github.pdh.meeting_room.stats.dto.RoomStatResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;

// 7단계: 회의실 통계 (S1)
@SpringBootTest
@Transactional
class StatsServiceTest {

    // 예약을 만들려면 T4(미래, 14일 이내)를 통과해야 해서 "지금"을 12-14 09:00으로 고정
    @TestConfiguration
    static class FixedClockConfig {
        @Bean
        @Primary
        Clock fixedClock() {
            ZoneId seoul = ZoneId.of("Asia/Seoul");
            return Clock.fixed(LocalDateTime.of(2026, 12, 14, 9, 0).atZone(seoul).toInstant(), seoul);
        }
    }

    @Autowired StatsService statsService;
    @Autowired ReservationService reservationService;
    @Autowired MemberService memberService;
    @Autowired RoomService roomService;

    Long memberId;
    Long roomA;   // 예약 2건
    Long roomB;   // 예약 2건 중 1건 취소 → 1건
    Long roomC;   // 예약 0건

    static final LocalDate DAY1 = LocalDate.of(2026, 12, 21);
    static final LocalDate DAY2 = LocalDate.of(2026, 12, 22);

    @BeforeEach
    void setUp() {
        memberId = memberService.create(new MemberRequest("주최자", "org@test.com")).id();
        roomA = roomService.create(new RoomRequest("A실", 4, 1)).id();
        roomB = roomService.create(new RoomRequest("B실", 4, 1)).id();
        roomC = roomService.create(new RoomRequest("C실", 4, 1)).id();

        // A: 12-21에 2건
        reserve(roomA, DAY1, 10);
        reserve(roomA, DAY1, 13);

        // B: 12-21에 2건, 그중 1건 취소
        reserve(roomB, DAY1, 10);
        Long cancelId = reserve(roomB, DAY1, 13);
        reservationService.cancel(cancelId);

        // C: 예약 없음
    }

    // hour시 ~ hour+1시 예약 하나 만들고 id 반환
    private Long reserve(Long roomId, LocalDate day, int hour) {
        return reservationService.create(new ReservationRequest(
                roomId, memberId, "회의",
                day.atTime(hour, 0), day.atTime(hour + 1, 0),
                List.of())).id();
    }

    @Test
    @DisplayName("취소 제외, 0건 회의실 포함, 예약 수 많은 순")
    void roomStats_basic() {
        List<RoomStatResponse> result = statsService.roomStats(DAY1, DAY1);

        // tuple: 한 행에서 여러 값을 한 번에 비교 (이름, 예약 수)
        // containsExactly: 순서까지 확인 → 정렬(예약 수 내림차순)도 같이 검증
        assertThat(result)
                .extracting(RoomStatResponse::roomName, RoomStatResponse::reservationCount)
                .containsExactly(
                        tuple("A실", 2L),
                        tuple("B실", 1L),    // 취소된 1건은 안 셈
                        tuple("C실", 0L));   // 0건이어도 빠지지 않음
    }

    @Test
    @DisplayName("기간 밖의 예약은 세지 않음 (to 다음 날 예약은 제외)")
    void roomStats_outOfPeriod() {
        reserve(roomC, DAY2, 10);   // 12-22 예약

        // 12-21 하루만 조회 → C의 12-22 예약은 안 셈
        List<RoomStatResponse> result = statsService.roomStats(DAY1, DAY1);

        assertThat(result)
                .filteredOn(r -> r.roomName().equals("C실"))
                .extracting(RoomStatResponse::reservationCount)
                .containsExactly(0L);
    }

    @Test
    @DisplayName("to 날짜의 늦은 시각 예약도 포함 (to는 그날 하루 끝까지)")
    void roomStats_toIsInclusive() {
        reserve(roomC, DAY2, 20);   // 12-22 20:00 ~ 21:00

        List<RoomStatResponse> result = statsService.roomStats(DAY1, DAY2);

        assertThat(result)
                .filteredOn(r -> r.roomName().equals("C실"))
                .extracting(RoomStatResponse::reservationCount)
                .containsExactly(1L);
    }

    @Test
    @DisplayName("예약이 하나도 없는 기간이면 모든 회의실이 0건")
    void roomStats_emptyPeriod() {
        List<RoomStatResponse> result = statsService.roomStats(LocalDate.of(2027, 1, 1), LocalDate.of(2027, 1, 31));

        assertThat(result)
                .extracting(RoomStatResponse::reservationCount)
                .containsOnly(0L);   // 전부 0
        assertThat(result).hasSize(3);
    }

    @Test
    @DisplayName("from > to 이면 400 S001")
    void roomStats_invalidPeriod() {
        assertThatThrownBy(() -> statsService.roomStats(DAY2, DAY1))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.INVALID_PERIOD);
    }
}