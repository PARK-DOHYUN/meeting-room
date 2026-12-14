package io.github.pdh.meeting_room.room.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record RoomUpdateRequest(
        @NotBlank(message = "회의실 이름은 필수입니다.")
        @Size(max = 30,message = "이름은 30자 이하여야 합니다.")
        String name,
        @NotBlank(message = "수용 인원은 필수입니다..")
        @Positive(message = "양수여야 합니다.")
        @Size(min = 2,max = 30,message = "수용 인원은 2명 이상 30명 이하여야 합니다.")
        int capacity
) {
}
