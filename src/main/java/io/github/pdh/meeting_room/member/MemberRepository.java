package io.github.pdh.meeting_room.member;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MemberRepository extends JpaRepository<Member, Long> {
    // 이메일 존재
    boolean existsByEmail(String email);

    Page<Member> findAll(Pageable pageable);
}
