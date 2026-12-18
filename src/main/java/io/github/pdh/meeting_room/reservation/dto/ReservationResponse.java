package io.github.pdh.meeting_room.reservation.dto;

import io.github.pdh.meeting_room.reservation.Reservation;
import io.github.pdh.meeting_room.reservation.ReservationStatus;

import java.time.LocalDateTime;

public record ReservationResponse(
        Long id,
        Long roomId,
        String roomName,
        Long organizerId,
        String organizerName,
        String title,
        LocalDateTime startAt,
        LocalDateTime endAt,
        ReservationStatus status,
        boolean noShow
) {
    public static ReservationResponse from(Reservation reservation, boolean noShow){
        return new ReservationResponse(
                reservation.getId(),
                reservation.getRoom().getId(),
                reservation.getRoom().getName(),
                reservation.getOrganizer().getId(),
                reservation.getOrganizer().getName(),
                reservation.getTitle(),
                reservation.getStartAt(),
                reservation.getEndAt(),
                reservation.getStatus(),
                noShow
        );

    }
}
