package io.github.pdh.meeting_room.reservationParticipant.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

// V7: 참석자 추가 요청 (요구사항 6-1: 필수, 1 이상)
public record ParticipantRequest(

        @NotNull(message = "회원 id는 필수입니다.")
        @Positive(message = "회원 id는 1 이상이어야 합니다.")
        Long memberId
) {
}