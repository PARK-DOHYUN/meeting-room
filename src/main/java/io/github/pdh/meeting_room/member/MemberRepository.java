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

}
