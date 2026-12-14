package io.github.pdh.meeting_room.room.dto;

import jakarta.validation.constraints.*;

public record RoomUpdateRequest(
        @Pattern(regexp = ".*\\S.*", message = "회의실 이름은 빈 값일 수 없습니다.")
        @Size(max = 30,message = "이름은 30자 이하여야 합니다.")
        String name,

        @Min(value = 2, message = "수용 인원은 2명 이상이어야 합니다.")
        @Max( value = 30,message = "수용 인원은 30명 이하여야 합니다.")
        Integer capacity
) {
}
