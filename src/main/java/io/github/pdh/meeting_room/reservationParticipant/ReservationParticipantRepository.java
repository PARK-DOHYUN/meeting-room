package io.github.pdh.meeting_room.reservationParticipant;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ReservationParticipantRepository extends JpaRepository<ReservationParticipant, Long> {
    // reservation.id가 같은 참석자 행 전부
// ReservationId → 엔티티의 reservation 필드 안의 id로 풀림 (RoomId와 같은 원리)
    List<ReservationParticipant> findAllByReservationId(Long reservationId);
}
