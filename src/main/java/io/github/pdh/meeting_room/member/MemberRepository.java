package io.github.pdh.meeting_room.member;

import io.github.pdh.meeting_room.reservation.ReservationStatus;
import io.github.pdh.meeting_room.stats.dto.RoomStatResponse;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface MemberRepository extends JpaRepository<Member, Long> {
    // 이메일 존재
    boolean existsByEmail(String email);

    @Query("""
        SELECT new io.github.pdh.meeting_room.stats.dto.RoomStatResponse(r.id, r.name, COUNT(res))
        FROM Room r
        LEFT JOIN Reservation res
               ON res.room = r
              AND res.status <> :cancelled
              AND res.startAt >= :from
              AND res.startAt < :to
        GROUP BY r.id, r.name
        ORDER BY COUNT(res) DESC, r.id ASC
        """)
    List<RoomStatResponse> findRoomStats(
            @Param("cancelled") ReservationStatus cancelled,
            @Param("from") LocalDateTime from,
            @Param("to") LocalDateTime to);
}
