package io.github.pdh.meeting_room.member.dto;

import io.github.pdh.meeting_room.member.Member;

public record MemberResponse(
        String name,
        String email
) {
    public static MemberResponse from(Member member){
        return new MemberResponse(member.getName(),member.getEmail());
    }
}
