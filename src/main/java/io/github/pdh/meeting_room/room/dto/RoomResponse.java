package io.github.pdh.meeting_room.room.dto;

import io.github.pdh.meeting_room.room.Room;
import org.springframework.cglib.core.Local;

import java.time.LocalDateTime;

public record RoomResponse(
        Long id,
        String name,
        int capacity,
        int floor,
        boolean active,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
    public static RoomResponse from(Room room){
        return new RoomResponse(
                room.getId(), room.getName(),room.getCapacity(),room.getFloor(),room.isActive(),
                room.getCreatedAt(),room.getUpdatedAt()
        );
    }

}
