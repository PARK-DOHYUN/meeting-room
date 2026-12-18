package io.github.pdh.meeting_room.reservation;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;

public interface ReservationRepository extends JpaRepository<Reservation, Long> {
    boolean existsByRoomIdAndStatusNotAndEndAtAfterAndStartAtBefore(
            Long roomId, ReservationStatus status, LocalDateTime newStartAt, LocalDateTime newEndAt);
}
