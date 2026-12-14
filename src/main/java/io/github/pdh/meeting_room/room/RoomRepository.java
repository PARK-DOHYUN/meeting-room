package io.github.pdh.meeting_room.room;

import io.github.pdh.meeting_room.room.dto.RoomResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RoomRepository extends JpaRepository<Room, Long> {

    // 회의실 이름 중복 확인
    boolean existsByName(String name);

    // 회의실 목록+ 최소 수용 인원, 활성 여부 검색 + 페이징
    Page<Room> findAllByCapacityGreaterThanEqualAndActive(int capacity, boolean active, Pageable pageable);
    Page<Room> findAllByCapacityGreaterThanEqual(int capacity,Pageable pageable);
}
