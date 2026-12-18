package io.github.pdh.meeting_room.stats.dto;

public record RoomStatResponse(
        Long roomId,
        String roomName,
        Long reservationCount
) {
}
