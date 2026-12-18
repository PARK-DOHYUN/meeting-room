package io.github.pdh.meeting_room.reservation.dto;

import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;

// V4: 예약 시간 변경 요청 (PATCH /api/reservations/{reservationId}/time)
// 필수 여부만 검사. 30분 단위, 업무 시간, 미래·14일 이내 같은 규칙은 서비스의 validateTime에서
// 왜: T4는 Clock이 필요한데 DTO는 Clock을 못 쓰고, 에러 코드도 V002~V005로 나가야 해서
public record ReservationTimeRequest(

        @NotNull(message = "시작 시각은 필수입니다.")
        LocalDateTime startAt,

        @NotNull(message = "종료 시각은 필수입니다.")
        LocalDateTime endAt
) {
}