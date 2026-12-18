package io.github.pdh.meeting_room.reservation;

import io.github.pdh.meeting_room.global.exception.BusinessException;
import io.github.pdh.meeting_room.global.exception.ErrorCode;
import io.github.pdh.meeting_room.member.MemberService;
import io.github.pdh.meeting_room.member.dto.MemberRequest;
import io.github.pdh.meeting_room.reservation.dto.ReservationDetailResponse;
import io.github.pdh.meeting_room.reservation.dto.ReservationRequest;
import io.github.pdh.meeting_room.reservationParticipant.dto.ParticipantResponse;
import io.github.pdh.meeting_room.room.RoomService;
import io.github.pdh.meeting_room.room.dto.RoomRequest;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@Transactional
class ReservationServiceTest {

    // ===== 시계 고정 =====
    // 테스트 안에서만 쓰는 설정. "지금"을 2026-12-14 09:00(서울)으로 멈춘 시계를 등록
    // 왜: 진짜 시계를 쓰면 날짜가 지날수록 T4(14일 이내) 때문에 테스트가 깨짐
    // @Primary: ClockConfig의 시계와 이 시계가 둘 다 있을 때 이쪽을 먼저 주입
    @TestConfiguration
    static class FixedClockConfig {
        @Bean
        @Primary
        Clock fixedClock() {
            ZoneId seoul = ZoneId.of("Asia/Seoul");
            return Clock.fixed(LocalDateTime.of(2026, 12, 14, 9, 0).atZone(seoul).toInstant(), seoul);
        }
    }

    @Autowired ReservationService service;
    @Autowired MemberService memberService;
    @Autowired RoomService roomService;

    // 테스트마다 새로 만드는 기본 데이터 (테스트가 끝나면 롤백됨)
    Long organizerId;
    Long member2Id;
    Long member3Id;
    Long roomId;        // 4인실

    // 예약 날짜: 고정된 "지금"(12-14)의 7일 뒤 → T4를 항상 통과
    static final String DAY = "2026-12-21T";

    // @BeforeEach: 각 @Test 실행 직전에 매번 실행
    // 왜: 모든 테스트가 회원 3명과 회의실이 필요하니 준비 코드를 한곳에
    @BeforeEach
    void setUp() {
        organizerId = memberService.create(new MemberRequest("주최자", "org@test.com")).id();
        member2Id = memberService.create(new MemberRequest("회원2", "m2@test.com")).id();
        member3Id = memberService.create(new MemberRequest("회원3", "m3@test.com")).id();
        roomId = roomService.create(new RoomRequest("A실", 4, 1)).id();
    }

    // ===== 도우미 메서드 =====

    // "10:00", "11:00"처럼 시각만 넣으면 12-21 날짜로 요청을 만들어 줌
    private ReservationRequest request(Long roomId, String start, String end, List<Long> participantIds) {
        return new ReservationRequest(
                roomId, organizerId, "회의",
                LocalDateTime.parse(DAY + start + ":00"),
                LocalDateTime.parse(DAY + end + ":00"),
                participantIds);
    }

    // "이 코드를 실행하면 이 ErrorCode로 BusinessException이 난다"를 한 줄로
    private void assertError(ThrowingCallable call, ErrorCode expected) {
        assertThatThrownBy(call)
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(expected);
    }

    // ===== 정상 =====

    @Test
    @DisplayName("예약 성공: 주최자가 참석자에 자동 포함되고 노쇼는 false")
    void create_success() {
        // when
        ReservationDetailResponse response =
                service.create(request(roomId, "10:00", "11:00", List.of(member2Id, member3Id)));

        // then
        assertThat(response.id()).isNotNull();
        assertThat(response.status()).isEqualTo(ReservationStatus.RESERVED);
        assertThat(response.noShow()).isFalse();
        assertThat(response.checkedInAt()).isNull();
        // 주최자 + 2명 = 3명 (P1)
        assertThat(response.participants())
                .extracting(ParticipantResponse::memberId)
                .containsExactlyInAnyOrder(organizerId, member2Id, member3Id);
    }

    @Test
    @DisplayName("참석자 없이 예약하면 주최자 혼자 참석자")
    void create_organizerOnly() {
        ReservationDetailResponse response = service.create(request(roomId, "10:00", "11:00", null));

        assertThat(response.participants())
                .extracting(ParticipantResponse::memberId)
                .containsExactly(organizerId);
    }

    // ===== 시간 규칙 T1~T4 (400) =====

    // @ParameterizedTest: 같은 테스트를 값만 바꿔 여러 번 돌림
    // @CsvSource: 한 줄 = 한 번 실행. 쉼표로 나눈 값이 순서대로 파라미터에 들어감
    @ParameterizedTest(name = "[{index}] {0}~{1} → {2}")
    @CsvSource({
            "10:00, 10:00, INVALID_TIME_RANGE",     // T1 길이 0
            "11:00, 10:00, INVALID_TIME_RANGE",     // T1 끝이 시작보다 앞
            "10:00, 14:30, INVALID_TIME_RANGE",     // T1 4시간 30분
            "10:15, 11:15, INVALID_TIME_UNIT",      // T2 30분 단위 아님
            "08:30, 09:30, OUT_OF_BUSINESS_HOURS",  // T3 09:00 이전 시작
            "20:30, 21:30, OUT_OF_BUSINESS_HOURS"   // T3 21:00 이후 끝
    })
    @DisplayName("시간 규칙 위반 → 각 ErrorCode")
    void create_invalidTime(String start, String end, ErrorCode expected) {
        assertError(() -> service.create(request(roomId, start, end, List.of())), expected);
    }

    @ParameterizedTest(name = "[{index}] {0}~{1} 통과")
    @CsvSource({
            "10:00, 14:00",     // T1 딱 4시간
            "10:00, 10:30",     // T1 딱 30분
            "09:00, 10:00",     // T3 시작 경계
            "20:30, 21:00"      // T3 끝 경계
    })
    @DisplayName("시간 규칙 경계값은 통과")
    void create_timeBoundary(String start, String end) {
        assertThat(service.create(request(roomId, start, end, List.of())).id()).isNotNull();
    }

    @Test
    @DisplayName("T4: 지금(12-14 09:00) 정각이나 과거는 400")
    void create_notFuture() {
        ReservationRequest now = new ReservationRequest(roomId, organizerId, "회의",
                LocalDateTime.of(2026, 12, 14, 9, 0), LocalDateTime.of(2026, 12, 14, 10, 0), List.of());
        ReservationRequest yesterday = new ReservationRequest(roomId, organizerId, "회의",
                LocalDateTime.of(2026, 12, 13, 10, 0), LocalDateTime.of(2026, 12, 13, 11, 0), List.of());

        assertError(() -> service.create(now), ErrorCode.INVALID_RESERVATION_DATE);
        assertError(() -> service.create(yesterday), ErrorCode.INVALID_RESERVATION_DATE);
    }

    @Test
    @DisplayName("T4: 14일 뒤 날짜는 늦은 시각이어도 가능, 15일 뒤는 400")
    void create_14days() {
        ReservationRequest day14 = new ReservationRequest(roomId, organizerId, "회의",
                LocalDateTime.of(2026, 12, 28, 18, 0), LocalDateTime.of(2026, 12, 28, 19, 0), List.of());
        ReservationRequest day15 = new ReservationRequest(roomId, organizerId, "회의",
                LocalDateTime.of(2026, 12, 29, 10, 0), LocalDateTime.of(2026, 12, 29, 11, 0), List.of());

        assertThat(service.create(day14).id()).isNotNull();
        assertError(() -> service.create(day15), ErrorCode.INVALID_RESERVATION_DATE);
    }

    // ===== 겹침 (6-3 표) =====

    @ParameterizedTest(name = "[{index}] 기존 10:00~11:00, 새 {0}~{1} → 겹침 {2}")
    @CsvSource({
            "09:00, 10:00, false",   // 끝 = 시작 → 가능
            "11:00, 12:00, false",   // 시작 = 끝 → 가능
            "09:30, 10:30, true",    // 앞부분 겹침
            "10:30, 11:30, true",    // 뒷부분 겹침
            "09:30, 11:30, true",    // 감쌈
            "10:00, 11:00, true"     // 똑같음
    })
    @DisplayName("겹침 검사")
    void create_overlap(String start, String end, boolean conflict) {
        // given: 기존 예약 10:00~11:00
        service.create(request(roomId, "10:00", "11:00", List.of()));

        ReservationRequest newRequest = request(roomId, start, end, List.of());

        // when & then
        if (conflict) {
            assertError(() -> service.create(newRequest), ErrorCode.TIME_CONFLICT);
        } else {
            assertThat(service.create(newRequest).id()).isNotNull();
        }
    }

    @Test
    @DisplayName("다른 회의실은 같은 시간이어도 가능")
    void create_otherRoom() {
        Long otherRoomId = roomService.create(new RoomRequest("B실", 4, 1)).id();
        service.create(request(roomId, "10:00", "11:00", List.of()));

        assertThat(service.create(request(otherRoomId, "10:00", "11:00", List.of())).id()).isNotNull();
    }

    // TODO 6단계: "취소된 예약은 겹침에서 무시" — 취소 기능을 만든 뒤 추가

    // ===== 참석자, 회의실 (404, 409) =====

    @Test
    @DisplayName("P2: 없는 회원이 참석자에 있으면 404")
    void create_memberNotFound() {
        assertError(() -> service.create(request(roomId, "10:00", "11:00", List.of(member2Id, 9999L))),
                ErrorCode.MEMBER_NOT_FOUND);
    }

    @Test
    @DisplayName("P3: 같은 회원이 두 번이면 409 (404가 아님)")
    void create_duplicateParticipant() {
        assertError(() -> service.create(request(roomId, "10:00", "11:00", List.of(member2Id, member2Id))),
                ErrorCode.DUPLICATE_PARTICIPANT);
    }

    @Test
    @DisplayName("P3: 주최자를 참석자에 넣으면 409")
    void create_organizerInParticipants() {
        assertError(() -> service.create(request(roomId, "10:00", "11:00", List.of(organizerId))),
                ErrorCode.DUPLICATE_PARTICIPANT);
    }

    @Test
    @DisplayName("P4: 주최자 포함 인원이 수용 인원을 넘으면 409")
    void create_capacityExceeded() {
        Long smallRoomId = roomService.create(new RoomRequest("2인실", 2, 1)).id();

        // 주최자 + 2명 = 3명 > 2
        assertError(() -> service.create(request(smallRoomId, "10:00", "11:00", List.of(member2Id, member3Id))),
                ErrorCode.CAPACITY_EXCEEDED);
    }

    @Test
    @DisplayName("P4 경계: 주최자 포함 인원이 수용 인원과 같으면 가능")
    void create_capacityExact() {
        Long smallRoomId = roomService.create(new RoomRequest("2인실", 2, 1)).id();

        assertThat(service.create(request(smallRoomId, "10:00", "11:00", List.of(member2Id))).id()).isNotNull();
    }

    @Test
    @DisplayName("RM2: 비활성 회의실은 409")
    void create_inactiveRoom() {
        roomService.deactivate(roomId);

        assertError(() -> service.create(request(roomId, "10:00", "11:00", List.of())),
                ErrorCode.ROOM_INACTIVE);
    }

    // ===== 검사 순서 (6-7) =====

    @Test
    @DisplayName("순서: 중복 참석자(P3)와 겹침이 동시에 걸리면 P3가 먼저")
    void create_order_duplicateBeforeOverlap() {
        service.create(request(roomId, "10:00", "11:00", List.of()));

        assertError(() -> service.create(request(roomId, "10:00", "11:00", List.of(organizerId))),
                ErrorCode.DUPLICATE_PARTICIPANT);
    }

    @Test
    @DisplayName("순서: 없는 회원(404)과 시간 위반(400)이 동시에 걸리면 404가 먼저")
    void create_order_notFoundBeforeTime() {
        assertError(() -> service.create(request(roomId, "10:15", "11:15", List.of(9999L))),
                ErrorCode.MEMBER_NOT_FOUND);
    }
}