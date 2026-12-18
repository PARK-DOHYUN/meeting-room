package io.github.pdh.meeting_room.reservation.dto;

import io.github.pdh.meeting_room.reservation.Reservation;
import io.github.pdh.meeting_room.reservation.ReservationStatus;
import io.github.pdh.meeting_room.reservationParticipant.dto.ParticipantResponse;

import java.time.LocalDateTime;
import java.util.List;

public record ReservationDetailResponse(
        Long id,
        Long roomId,
        String roomName,
        Long organizerId,
        String organizerName,
        String title,
        LocalDateTime startAt,
        LocalDateTime endAt,
        ReservationStatus status,
        boolean noShow,
        LocalDateTime checkedInAt,
        List<ParticipantResponse> participants
) {
    public static ReservationDetailResponse from(Reservation reservation, boolean noShow, List<ParticipantResponse> participants){
        return new ReservationDetailResponse(
                reservation.getId(),
                reservation.getRoom().getId(),
                reservation.getRoom().getName(),
                reservation.getOrganizer().getId(),
                reservation.getOrganizer().getName(),
                reservation.getTitle(),
                reservation.getStartAt(),
                reservation.getEndAt(),
                reservation.getStatus(),
                noShow,
                reservation.getCheckedInAt(),
                participants
        );
    }
}
