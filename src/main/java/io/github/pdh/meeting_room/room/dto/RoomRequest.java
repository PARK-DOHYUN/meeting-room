package io.github.pdh.meeting_room.room.dto;

import io.github.pdh.meeting_room.room.Room;
import jakarta.validation.constraints.*;

public record RoomRequest (
    @NotBlank(message = "회의실 이름은 필수입니다.")
    @Size(max = 30,message = "이름은 30자 이하여야 합니다.")
    String name,

    @NotNull(message = "수용 인원은 필수입니다.")
    @Min(value = 2, message = "수용 인원은 2명 이상이어야 합니다.")
    @Max(value = 30,message = "수용 인원은 30명 이하여야 합니다.")
    Integer capacity,

    @NotNull(message = "층은 필수입니다.")
    @Positive(message = "양수여야 합니다.")
    @Max(value = 20,message = "층은 20층 이하여야 합니다.")
    Integer floor
    ){
    public Room toEntity(){
        return Room.builder()
                .name(name)
                .capacity(capacity)
                .floor(floor)
                .build();
    }
}
