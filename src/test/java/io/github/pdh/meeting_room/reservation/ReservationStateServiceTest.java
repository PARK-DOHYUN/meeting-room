package io.github.pdh.meeting_room.reservation;

import io.github.pdh.meeting_room.global.exception.BusinessException;
import io.github.pdh.meeting_room.global.exception.ErrorCode;
import io.github.pdh.meeting_room.member.MemberService;
import io.github.pdh.meeting_room.member.dto.MemberRequest;
import io.github.pdh.meeting_room.reservation.dto.ReservationDetailResponse;
import io.github.pdh.meeting_room.reservation.dto.ReservationRequest;
import io.github.pdh.meeting_room.reservation.dto.ReservationTimeRequest;
import io.github.pdh.meeting_room.reservationParticipant.dto.ParticipantRequest;
import io.github.pdh.meeting_room.reservationParticipant.dto.ParticipantResponse;
import io.github.pdh.meeting_room.room.RoomService;
import io.github.pdh.meeting_room.room.dto.RoomRequest;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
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
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

// 6단계: 상태 변경 (V4 시간 변경, V5 체크인, V6 취소, V7 참석자 추가, V8 참석자 제외, 노쇼)
@SpringBootTest
@Transactional
class ReservationStateServiceTest {

    // ===== 바꿀 수 있는 시계 =====
    // 체크인처럼 "예약은 12-14에 만들고, 체크인은 12-21 09:50에" 하려면
    // 한 테스트 안에서 "지금"을 옮길 수 있어야 함 → setNow()로 시각을 바꾸는 시계
    static class MutableClock extends Clock {
        private static final ZoneId SEOUL = ZoneId.of("Asia/Seoul");
        private Instant instant;

        void setNow(LocalDateTime now) {
            this.instant = now.atZone(SEOUL).toInstant();
        }

        @Override public ZoneId getZone() { return SEOUL; }
        @Override public Clock withZone(ZoneId zone) { return this; }
        @Override public Instant instant() { return instant; }
    }

    @TestConfiguration
    static class ClockTestConfig {
        @Bean
        @Primary   // ClockConfig의 진짜 시계보다 이 시계를 먼저 주입
        MutableClock mutableClock() {
            return new MutableClock();
        }
    }

    @Autowired MutableClock clock;
    @Autowired ReservationService service;
    @Autowired MemberService memberService;
    @Autowired RoomService roomService;

    Long organizerId;
    Long member2Id;
    Long member3Id;
    Long roomId;            // 3인실
    Long reservationId;     // 12-21 10:00~11:00, 참석자: 주최자 + 회원2

    static final LocalDateTime START = LocalDateTime.of(2026, 12, 21, 10, 0);

    @BeforeEach
    void setUp() {
        // 예약은 12-14 09:00에 만든다고 가정 (T4 통과)
        clock.setNow(LocalDateTime.of(2026, 12, 14, 9, 0));

        organizerId = memberService.create(new MemberRequest("주최자", "org@test.com")).id();
        member2Id = memberService.create(new MemberRequest("회원2", "m2@test.com")).id();
        member3Id = memberService.create(new MemberRequest("회원3", "m3@test.com")).id();
        roomId = roomService.create(new RoomRequest("A실", 3, 1)).id();

        reservationId = service.create(new ReservationRequest(
                roomId, organizerId, "회의", START, START.plusHours(1), List.of(member2Id))).id();
    }

    // ===== 도우미 =====

    private void assertError(ThrowingCallable call, ErrorCode expected) {
        assertThatThrownBy(call)
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(expected);
    }

    // "10:30", "11:30" → 12-21 시각으로 시간 변경 요청
    private ReservationTimeRequest time(String start, String end) {
        return new ReservationTimeRequest(
                LocalDateTime.parse("2026-12-21T" + start + ":00"),
                LocalDateTime.parse("2026-12-21T" + end + ":00"));
    }

    // =========================================================
    // V5 체크인: 시작 10분 전 ≤ now ≤ 시작 10분 후
    // =========================================================

    @Test
    @DisplayName("체크인: 시작 10분 전 가능, checkedInAt = now")
    void checkIn_10minBefore() {
        clock.setNow(START.minusMinutes(10));

        ReservationDetailResponse response = service.checkIn(reservationId);

        assertThat(response.status()).isEqualTo(ReservationStatus.CHECKED_IN);
        assertThat(response.checkedInAt()).isEqualTo(START.minusMinutes(10));
    }

    @Test
    @DisplayName("체크인: 시작 11분 전은 409")
    void checkIn_11minBefore() {
        clock.setNow(START.minusMinutes(11));
        assertError(() -> service.checkIn(reservationId), ErrorCode.CHECK_IN_NOT_ALLOWED);
    }

    @Test
    @DisplayName("체크인: 시작 10분 후 가능")
    void checkIn_10minAfter() {
        clock.setNow(START.plusMinutes(10));
        assertThat(service.checkIn(reservationId).status()).isEqualTo(ReservationStatus.CHECKED_IN);
    }

    @Test
    @DisplayName("체크인: 시작 11분 후는 409")
    void checkIn_11minAfter() {
        clock.setNow(START.plusMinutes(11));
        assertError(() -> service.checkIn(reservationId), ErrorCode.CHECK_IN_NOT_ALLOWED);
    }

    @Test
    @DisplayName("체크인: 취소된 예약은 409 (상태)")
    void checkIn_cancelled() {
        service.cancel(reservationId);
        clock.setNow(START);
        assertError(() -> service.checkIn(reservationId), ErrorCode.INVALID_STATUS_TRANSITION);
    }

    // =========================================================
    // 노쇼: RESERVED이고 now > 시작 + 10분
    // =========================================================

    @Test
    @DisplayName("노쇼: 시작 10분 후는 false, 11분 후는 true")
    void noShow_boundary() {
        clock.setNow(START.plusMinutes(10));
        assertThat(service.findById(reservationId).noShow()).isFalse();

        clock.setNow(START.plusMinutes(11));
        assertThat(service.findById(reservationId).noShow()).isTrue();
    }

    @Test
    @DisplayName("노쇼: 체크인한 예약은 시간이 지나도 false")
    void noShow_checkedIn() {
        clock.setNow(START);
        service.checkIn(reservationId);

        clock.setNow(START.plusMinutes(30));
        assertThat(service.findById(reservationId).noShow()).isFalse();
    }

    // =========================================================
    // V6 취소: RESERVED이고 now < 시작
    // =========================================================

    @Test
    @DisplayName("취소: 시작 1분 전 가능")
    void cancel_1minBefore() {
        clock.setNow(START.minusMinutes(1));
        assertThat(service.cancel(reservationId).status()).isEqualTo(ReservationStatus.CANCELLED);
    }

    @Test
    @DisplayName("취소: 시작 정각은 409")
    void cancel_atStart() {
        clock.setNow(START);
        assertError(() -> service.cancel(reservationId), ErrorCode.RESERVATION_ALREADY_STARTED);
    }

    @Test
    @DisplayName("취소: 두 번 취소하면 409 (상태)")
    void cancel_twice() {
        service.cancel(reservationId);
        assertError(() -> service.cancel(reservationId), ErrorCode.INVALID_STATUS_TRANSITION);
    }

    @Test
    @DisplayName("취소: 취소된 예약은 겹침에서 무시 → 같은 시간에 새 예약 가능")
    void cancel_thenSameTime() {
        service.cancel(reservationId);

        Long newId = service.create(new ReservationRequest(
                roomId, member3Id, "새 회의", START, START.plusHours(1), List.of())).id();
        assertThat(newId).isNotNull();
    }

    // =========================================================
    // V4 시간 변경
    // =========================================================

    @Test
    @DisplayName("시간 변경: 다른 시간으로 옮기기")
    void changeTime_success() {
        ReservationDetailResponse response = service.changeTime(reservationId, time("13:00", "14:00"));

        assertThat(response.startAt()).isEqualTo(LocalDateTime.of(2026, 12, 21, 13, 0));
        assertThat(response.endAt()).isEqualTo(LocalDateTime.of(2026, 12, 21, 14, 0));
    }

    @Test
    @DisplayName("시간 변경: 자기 시간을 늘리는 건 가능 (자기 자신은 겹침에서 빠짐)")
    void changeTime_extendSelf() {
        assertThat(service.changeTime(reservationId, time("10:00", "11:30")).endAt())
                .isEqualTo(LocalDateTime.of(2026, 12, 21, 11, 30));
    }

    @Test
    @DisplayName("시간 변경: 다른 예약과 겹치면 409")
    void changeTime_conflict() {
        // 12:00~13:00 다른 예약
        service.create(new ReservationRequest(
                roomId, member3Id, "다른 회의", START.plusHours(2), START.plusHours(3), List.of()));

        assertError(() -> service.changeTime(reservationId, time("11:30", "12:30")), ErrorCode.TIME_CONFLICT);
    }

    @Test
    @DisplayName("시간 변경: 다른 예약과 끝 = 시작이면 가능")
    void changeTime_touching() {
        service.create(new ReservationRequest(
                roomId, member3Id, "다른 회의", START.plusHours(2), START.plusHours(3), List.of()));

        assertThat(service.changeTime(reservationId, time("11:00", "12:00")).id()).isNotNull();
    }

    @Test
    @DisplayName("시간 변경: 시간 규칙 위반은 400 (T2)")
    void changeTime_invalidUnit() {
        assertError(() -> service.changeTime(reservationId, time("10:15", "11:15")), ErrorCode.INVALID_TIME_UNIT);
    }

    @Test
    @DisplayName("시간 변경: 취소된 예약은 409 (상태)")
    void changeTime_cancelled() {
        service.cancel(reservationId);
        assertError(() -> service.changeTime(reservationId, time("13:00", "14:00")),
                ErrorCode.INVALID_STATUS_TRANSITION);
    }

    @Test
    @DisplayName("시간 변경: 이미 시작한 예약은 409")
    void changeTime_started() {
        clock.setNow(START);   // 10:00 정각 = 시작됨
        // 새 시간은 지금(12-21 10:00)보다 미래여야 T4를 통과 → 13:00으로
        assertError(() -> service.changeTime(reservationId, time("13:00", "14:00")),
                ErrorCode.RESERVATION_ALREADY_STARTED);
    }

    @Test
    @DisplayName("시간 변경: 비활성 회의실은 409 (RM2)")
    void changeTime_inactiveRoom() {
        // RM3 때문에 "앞으로의 예약"이 있는 회의실은 비활성화가 안 됨
        // → 예약을 먼저 취소해서 앞으로의 예약을 없앤 뒤 비활성화
        service.cancel(reservationId);
        roomService.deactivate(roomId);

        // 6-7 순서: RM2(회의실)가 상태 검사(V007)보다 먼저라 R003이 나와야 함
        assertError(() -> service.changeTime(reservationId, time("13:00", "14:00")), ErrorCode.ROOM_INACTIVE);
    }

    @Test
    @DisplayName("시간 변경: 없는 예약은 404 (시간이 틀려도 404가 먼저)")
    void changeTime_notFound() {
        assertError(() -> service.changeTime(9999L, time("10:15", "11:15")), ErrorCode.RESERVATION_NOT_FOUND);
    }

    // =========================================================
    // V7 참석자 추가 (3인실, 지금 2명)
    // =========================================================

    @Test
    @DisplayName("참석자 추가: 성공하면 참석자 3명")
    void add_success() {
        ReservationDetailResponse response = service.addParticipant(reservationId, new ParticipantRequest(member3Id));

        assertThat(response.participants())
                .extracting(ParticipantResponse::memberId)
                .containsExactlyInAnyOrder(organizerId, member2Id, member3Id);
    }

    @Test
    @DisplayName("참석자 추가: 이미 참석자면 409 (P3)")
    void add_duplicate() {
        assertError(() -> service.addParticipant(reservationId, new ParticipantRequest(member2Id)),
                ErrorCode.DUPLICATE_PARTICIPANT);
    }

    @Test
    @DisplayName("참석자 추가: 꽉 찬 회의실이면 409 (P4)")
    void add_capacityExceeded() {
        service.addParticipant(reservationId, new ParticipantRequest(member3Id));   // 3명 = 꽉 참
        Long member4Id = memberService.create(new MemberRequest("회원4", "m4@test.com")).id();

        assertError(() -> service.addParticipant(reservationId, new ParticipantRequest(member4Id)),
                ErrorCode.CAPACITY_EXCEEDED);
    }

    @Test
    @DisplayName("참석자 추가: 없는 회원은 404")
    void add_memberNotFound() {
        assertError(() -> service.addParticipant(reservationId, new ParticipantRequest(9999L)),
                ErrorCode.MEMBER_NOT_FOUND);
    }

    @Test
    @DisplayName("참석자 추가: 시작한 뒤에는 409")
    void add_started() {
        clock.setNow(START);
        assertError(() -> service.addParticipant(reservationId, new ParticipantRequest(member3Id)),
                ErrorCode.RESERVATION_ALREADY_STARTED);
    }

    @Test
    @DisplayName("참석자 추가: 취소된 예약은 409 (상태)")
    void add_cancelled() {
        service.cancel(reservationId);
        assertError(() -> service.addParticipant(reservationId, new ParticipantRequest(member3Id)),
                ErrorCode.INVALID_STATUS_TRANSITION);
    }

    // =========================================================
    // V8 참석자 제외
    // =========================================================

    @Test
    @DisplayName("참석자 제외: 성공하면 실제로 빠짐")
    void remove_success() {
        service.removeParticipant(reservationId, member2Id);

        // 204라 응답이 없으니, 상세 조회로 정말 지워졌는지 확인
        assertThat(service.findById(reservationId).participants())
                .extracting(ParticipantResponse::memberId)
                .containsExactly(organizerId);
    }

    @Test
    @DisplayName("참석자 제외: 참석자가 아니면 404 (P5)")
    void remove_notParticipant() {
        assertError(() -> service.removeParticipant(reservationId, member3Id), ErrorCode.PARTICIPANT_NOT_FOUND);
    }

    @Test
    @DisplayName("참석자 제외: 주최자는 409 (P6)")
    void remove_organizer() {
        assertError(() -> service.removeParticipant(reservationId, organizerId), ErrorCode.CANNOT_REMOVE_ORGANIZER);
    }

    @Test
    @DisplayName("참석자 제외: 시작한 뒤에는 409")
    void remove_started() {
        clock.setNow(START);
        assertError(() -> service.removeParticipant(reservationId, member2Id), ErrorCode.RESERVATION_ALREADY_STARTED);
    }

    // =========================================================
    // RM3: 앞으로의 예약(RESERVED이고 시작이 now 이후)이 있으면 비활성화 불가
    // =========================================================

    @Test
    @DisplayName("RM3: 앞으로의 예약이 있으면 비활성화 409")
    void deactivate_upcoming() {
        assertError(() -> roomService.deactivate(roomId), ErrorCode.ROOM_HAS_UPCOMING_RESERVATIONS);
    }

    @Test
    @DisplayName("RM3: 예약을 취소하면 비활성화 가능")
    void deactivate_afterCancel() {
        service.cancel(reservationId);
        assertThat(roomService.deactivate(roomId).active()).isFalse();
    }

    @Test
    @DisplayName("RM3: 이미 시작한 예약만 있으면 비활성화 가능 (앞으로의 예약이 아님)")
    void deactivate_afterStart() {
        clock.setNow(START);   // 시작 정각 → "시작이 now 이후"가 아님
        assertThat(roomService.deactivate(roomId).active()).isFalse();
    }

    @Test
    @DisplayName("RM3: 시작 1분 전이면 아직 앞으로의 예약 → 409")
    void deactivate_1minBeforeStart() {
        clock.setNow(START.minusMinutes(1));
        assertError(() -> roomService.deactivate(roomId), ErrorCode.ROOM_HAS_UPCOMING_RESERVATIONS);
    }

    @Test
    @DisplayName("RM3 + RM4: 이미 비활성인 회의실은 다시 비활성화해도 200 (예약 검사 안 함)")
    void deactivate_twice() {
        service.cancel(reservationId);
        roomService.deactivate(roomId);

        assertThat(roomService.deactivate(roomId).active()).isFalse();
    }
}