package io.github.pdh.meeting_room.reservationParticipant;

import io.github.pdh.meeting_room.reservation.ReservationStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface ReservationParticipantRepository extends JpaRepository<ReservationParticipant, Long> {

    // P3, V7: 이미 참석자인지
    boolean existsByReservationIdAndMemberId(Long reservationId, Long memberId);

    // P4, V7: 지금 참석 인원 (주최자 포함)
    long countByReservationId(Long reservationId);

    // P5, V8: 지울 "그 행"을 DB에서 찾기 (없으면 참석자가 아님)
    Optional<ReservationParticipant> findByReservationIdAndMemberId(Long reservationId, Long memberId);

    // reservation.id가 같은 참석자 행 전부
    // ReservationId → 엔티티의 reservation 필드 안의 id로 풀림 (RoomId와 같은 원리)
    List<ReservationParticipant> findAllByReservationId(Long reservationId);

}
