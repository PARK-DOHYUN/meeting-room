package io.github.pdh.meeting_room.reservationParticipant.dto;

import io.github.pdh.meeting_room.member.Member;
import io.github.pdh.meeting_room.reservationParticipant.ReservationParticipant;

// 예약 상세 응답 안에 들어가는 참석자 한 명
// 왜 Member를 그대로 안 쓰나: 엔티티를 밖으로 내보내지 않고, 필요한 값(id, 이름, 이메일)만 보여 주려고
public record ParticipantResponse(
        Long memberId,
        String name,
        String email
) {
    // 참석자 행 하나 → 응답 하나
    // static: 객체 없이 ParticipantResponse.from(...)으로 바로 부르기 위해
    public static ParticipantResponse from(ReservationParticipant participant) {
        // 이름과 이메일은 참석자 행이 아니라 연결된 회원에 있음 → 한 번 더 들어가서 꺼냄
        Member member = participant.getMember();
        return new ParticipantResponse(member.getId(), member.getName(), member.getEmail());
    }
}