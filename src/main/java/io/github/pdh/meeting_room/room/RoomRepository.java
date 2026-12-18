package io.github.pdh.meeting_room.room;

import io.github.pdh.meeting_room.reservation.ReservationStatus;
import io.github.pdh.meeting_room.stats.dto.RoomStatResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface RoomRepository extends JpaRepository<Room, Long> {

    // 회의실 이름 중복 확인
    boolean existsByName(String name);
    boolean existsByNameAndIdNot(String name,Long id);

    // 회의실 목록+ 최소 수용 인원, 활성 여부 검색 + 페이징
    Page<Room> findAllByCapacityGreaterThanEqualAndActive(int capacity, boolean active, Pageable pageable);
    Page<Room> findAllByCapacityGreaterThanEqual(int capacity,Pageable pageable);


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
