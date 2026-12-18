package io.github.pdh.meeting_room.reservation;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;

public interface ReservationRepository extends JpaRepository<Reservation, Long> {

    boolean existsByRoomIdAndStatusAndStartAtAfter(Long id, ReservationStatus status, LocalDateTime startAtAfter);


    boolean existsByRoomIdAndStatusNotAndEndAtAfterAndStartAtBefore(
            Long roomId, ReservationStatus status, LocalDateTime newStartAt, LocalDateTime newEndAt);

    // 자기 자신(id)을 뺀 겹침 검사 — V4용
    boolean existsByRoomIdAndIdNotAndStatusNotAndEndAtAfterAndStartAtBefore(
            Long roomId, Long excludeId, ReservationStatus status,
            LocalDateTime newStartAt, LocalDateTime newEndAt);

    // 안 보낸 조건(null)은 건너뛰고, 보낸 조건만 AND로 적용
    @Query("""
            SELECT r FROM Reservation r
            WHERE (:roomId IS NULL OR r.room.id = :roomId)
              AND (:organizerId IS NULL OR r.organizer.id = :organizerId)
              AND (:status IS NULL OR r.status = :status)
              AND (:from IS NULL OR r.startAt >= :from)
              AND (:to IS NULL OR r.startAt < :to)
            """)
    Page<Reservation> search(
            @Param("roomId") Long roomId,
            @Param("organizerId") Long organizerId,
            @Param("status") ReservationStatus status,
            @Param("from") LocalDateTime from,
            @Param("to") LocalDateTime to,
            Pageable pageable);
}
