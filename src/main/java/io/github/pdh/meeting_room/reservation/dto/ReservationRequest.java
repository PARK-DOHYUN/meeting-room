package io.github.pdh.meeting_room.reservation.dto;

import io.github.pdh.meeting_room.member.Member;
import io.github.pdh.meeting_room.reservation.Reservation;
import io.github.pdh.meeting_room.room.Room;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;
import java.util.List;

public record ReservationRequest(

        // 필수 + 1 이상 (id는 0이나 음수가 없으니까)
        @NotNull(message = "회의실 id는 필수입니다.")
        @Positive(message = "회의실 id는 1 이상이어야 합니다.")
        Long roomId,

        @NotNull(message = "주최자 id는 필수입니다.")
        @Positive(message = "주최자 id는 1 이상이어야 합니다.")
        Long organizerId,

        // @NotBlank: null, "", "   " 전부 막음 (String 전용)
        @NotBlank(message = "회의 제목은 필수입니다.")
        @Size(max = 50, message = "회의 제목은 50자 이하여야 합니다.")
        String title,

        // 필수만 검사. "미래인가?"는 여기서 안 함
        // 왜: 지금 시각은 Clock으로 구해야 하는데 DTO는 Clock을 못 씀 → 서비스의 T4에서 검사
        @NotNull(message = "시작 시각은 필수입니다.")
        LocalDateTime startAt,

        @NotNull(message = "종료 시각은 필수입니다.")
        LocalDateTime endAt,

        // 리스트 자체는 없어도 됨(null → 서비스에서 빈 리스트로 바꿈) → 리스트에는 아무것도 안 붙임
        // 리스트 "안의 각 값"은 1 이상 → 꺾쇠 안, Long 바로 앞에 붙임
        List<@Positive(message = "참석자 id는 1 이상이어야 합니다.") Long> participantIds
) {
    // 참석자는 엔티티 필드가 아니라 ReservationParticipant로 따로 저장 → 여기서는 안 씀
    public Reservation toEntity(Room room, Member organizer) {
        return Reservation.builder()
                .room(room)
                .organizer(organizer)
                .title(title)
                .startAt(startAt)
                .endAt(endAt)
                .build();
    }
}