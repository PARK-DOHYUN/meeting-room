package io.github.pdh.meeting_room.reservation.dto;

import io.github.pdh.meeting_room.member.Member;
import io.github.pdh.meeting_room.reservation.Reservation;
import io.github.pdh.meeting_room.room.Room;

import java.time.LocalDateTime;

public record ReservationRequest(
        Long roomId,
        Long organizerId,
        String title,
        LocalDateTime startAt,
        LocalDateTime endAt
) {
    public Reservation toEntity(Room room, Member organizer){
        return Reservation.builder()
                .room(room)
                .organizer(organizer)
                .title(title)
                .startAt(startAt)
                .endAt(endAt)
                .build();
    }
}
