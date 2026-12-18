package io.github.pdh.meeting_room.member;

import io.github.pdh.meeting_room.state.dto.RoomStateResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface MemberRepository extends JpaRepository<Member, Long> {
    // 이메일 존재
    boolean existsByEmail(String email);

    @Query("""
            SELECT r, count(*)
                        FROM Room r LEFT JOIN ReservationParticipant p ON r.id = p.room_id
                        WHERE 
            """)
    List<RoomStateResponse> state();
}
