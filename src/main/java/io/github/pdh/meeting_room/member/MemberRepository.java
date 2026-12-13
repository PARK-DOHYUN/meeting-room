package io.github.pdh.meeting_room.member;

import org.springframework.data.jpa.repository.JpaRepository;

public interface MemberRepository extends JpaRepository {
    // 이메일 존재
    public boolean existsByEmail(String email);
}
