package io.github.pdh.meeting_room.member.dto;

import io.github.pdh.meeting_room.member.Member;

import java.time.LocalDateTime;

public record MemberResponse(
        Long id,
        String name,
        String email,
        LocalDateTime createdAt
) {
    public static MemberResponse from(Member member){
        return new MemberResponse(member.getId(), member.getName(),member.getEmail(), member.getCreatedAt());
    }
}
